package ru.sfedu.booking.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.notifications.NotificationType;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.UserStatus;
import ru.sfedu.booking.repository.DataStorage;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntityGraph;
import ru.sfedu.booking.repository.EntityLoader;
import ru.sfedu.booking.repository.EntitySettings;

public class StoredDataService {

    private static final Logger log = Logger.getLogger(StoredDataService.class);

    private final DataStorage storage;
    private final AuditedExecutor executor;
    private final RoomService roomService;
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final PromoCodeService promoCodeService;
    private final ReviewService reviewService;
    private final NotificationService notificationService = new NotificationService();

    public StoredDataService(DataStorage storage, AuditedExecutor executor, RoomService roomService,
                             BookingService bookingService, PaymentService paymentService,
                             PromoCodeService promoCodeService, ReviewService reviewService) {
        this.storage = storage;
        this.executor = executor;
        this.roomService = roomService;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.promoCodeService = promoCodeService;
        this.reviewService = reviewService;
    }

    public <T> CrudService<T, Long> crud(EntitySettings<T, Long> settings) {
        return new CrudService<>(storage, settings, storage.repository(settings.getType()), executor);
    }

    public <T> List<T> readAll(Class<T> type) {
        return new EntityGraph(storage).all(type);
    }

    public <T> Optional<T> read(Class<T> type, Long id) {
        return new EntityLoader(storage).find(type, id);
    }

    public Optional<Client> registerClient(Client client, LocalDateTime now) {
        if (client == null || now == null || client.getEmail() == null) {
            log.error("registerClient[0]: client, its email or now is null");
            return Optional.empty();
        }
        client.setEmail(client.getEmail().trim().toLowerCase(Locale.ROOT));
        client.setRegisteredAt(now);
        client.setStatus(UserStatus.ACTIVE);
        return crud(EntityCatalog.CLIENT).insert(client);
    }

    public Optional<Room> addRoom(Room room, LocalDateTime now) {
        if (room != null && !hasValidSlots(room)) {
            return Optional.empty();
        }
        if (roomService.addRoom(readAll(Room.class), room, now).isEmpty()) {
            return Optional.empty();
        }
        room.setId(null);
        Optional<Room> saved = crud(EntityCatalog.ROOM).insert(room);
        if (saved.isPresent()) {
            for (AvailabilitySlot slot : room.getSlots()) {
                slot.setId(null);
                slot.setRoom(room);
                required(crud(EntityCatalog.SLOT).insert(slot), "slot");
            }
        }
        return saved;
    }

    private boolean hasValidSlots(Room room) {
        if (room.getSlots() == null) {
            room.setSlots(new ArrayList<>());
        }
        for (AvailabilitySlot slot : room.getSlots()) {
            if (slot == null || EntityCatalog.SLOT.findViolation(slot).isPresent()) {
                log.error("hasValidSlots[0]: slot of room " + room.getName() + " is invalid, room is not added");
                return false;
            }
        }
        return true;
    }

    public Optional<Room> updateRoom(Room changes) {
        return roomService.updateRoom(readAll(Room.class), changes).flatMap(crud(EntityCatalog.ROOM)::modify);
    }

    public Optional<Room> deleteRoom(Long roomId) {
        Optional<Room> room = read(Room.class, roomId);
        return crud(EntityCatalog.ROOM).remove(roomId) ? room : Optional.empty();
    }

    public Optional<Booking> createBooking(Long clientId, Long roomId, LocalDateTime start, LocalDateTime end,
                                           int attendeesCount, LocalDateTime now) {
        EntityGraph data = new EntityGraph(storage);
        Client client = data.find(Client.class, clientId).orElse(null);
        Room room = data.find(Room.class, roomId).orElse(null);
        return saveNew(bookingService.createBooking(data.all(Booking.class), client, room, start, end,
                attendeesCount, now));
    }

    public Optional<Booking> repeatBooking(Long bookingId, LocalDateTime newStart, LocalDateTime now) {
        EntityGraph data = new EntityGraph(storage);
        Booking original = data.find(Booking.class, bookingId).orElse(null);
        return saveNew(bookingService.repeatBooking(data.all(Booking.class), original, newStart, now));
    }

    private Optional<Booking> saveNew(Optional<Booking> created) {
        created.ifPresent(booking -> booking.setId(null));
        return created.flatMap(crud(EntityCatalog.BOOKING)::insert);
    }

    public Optional<Booking> changeBooking(Long bookingId, LocalDateTime newStart, LocalDateTime newEnd,
                                           LocalDateTime now) {
        EntityGraph data = new EntityGraph(storage);
        Booking booking = data.find(Booking.class, bookingId).orElse(null);
        return bookingService.changeBooking(data.all(Booking.class), booking, newStart, newEnd, now)
                .flatMap(crud(EntityCatalog.BOOKING)::modify);
    }

    public Optional<Booking> extendBooking(Long bookingId, int extraHours, LocalDateTime now) {
        EntityGraph data = new EntityGraph(storage);
        Booking booking = data.find(Booking.class, bookingId).orElse(null);
        return bookingService.extendBooking(data.all(Booking.class), booking, extraHours, now)
                .flatMap(crud(EntityCatalog.BOOKING)::modify);
    }

    public Optional<Booking> cancelBooking(Long bookingId, String reason, LocalDateTime now) {
        Booking booking = read(Booking.class, bookingId).orElse(null);
        Optional<Booking> cancelled = bookingService.cancelBooking(booking, reason, now)
                .flatMap(crud(EntityCatalog.BOOKING)::modify);
        if (cancelled.isPresent()) {
            sendNotification(NotificationType.BOOKING_CANCELLED, booking, now);
        }
        return cancelled;
    }

    public Optional<Payment> payBooking(Long bookingId, PaymentMethod requestedMethod, String code, LocalDateTime now) {
        EntityGraph data = new EntityGraph(storage);
        Booking booking = data.find(Booking.class, bookingId).orElse(null);
        if (booking == null) {
            log.warn("payBooking[0]: booking " + bookingId + " not found");
            return Optional.empty();
        }
        boolean waitsForPayment = booking.getStatus() == BookingStatus.PENDING;
        Optional<Payment> payment = preparePayment(data, booking, requestedMethod, code, now);
        if (payment.isEmpty() || !savePayment(payment.get())) {
            if (waitsForPayment) {
                sendNotification(NotificationType.PAYMENT_FAILED, booking, now);
            }
            return Optional.empty();
        }
        sendNotification(NotificationType.PAYMENT_RECEIVED, booking, now);
        sendNotification(NotificationType.BOOKING_CONFIRMED, booking, now);
        return payment;
    }

    private Optional<Payment> preparePayment(EntityGraph data, Booking booking, PaymentMethod requestedMethod,
                                             String code, LocalDateTime now) {
        PromoCode promoCode = null;
        if (code != null) {
            promoCode = promoCodeService.findByCode(data.all(PromoCode.class), code).orElse(null);
            if (promoCode == null) {
                log.warn("preparePayment[0]: promo code " + code + " not found, payment is not made");
                return Optional.empty();
            }
        }
        PaymentMethod method = paymentService.choosePaymentMethod(booking.getClient(), requestedMethod).orElse(null);
        return paymentService.payBooking(data.all(Payment.class), booking, method, promoCode, now);
    }

    private boolean savePayment(Payment payment) {
        Invoice invoice = payment.getInvoice();
        payment.setId(null);
        invoice.setId(null);
        if (crud(EntityCatalog.PAYMENT).insert(payment).isEmpty()) {
            return false;
        }
        invoice.setNumber(Constants.INVOICE_NUMBER_PREFIX + payment.getId());
        required(crud(EntityCatalog.INVOICE).insert(invoice), "invoice");
        required(crud(EntityCatalog.BOOKING).modify(payment.getBooking()), "booking");
        return true;
    }

    private static void required(Optional<?> saved, String step) {
        if (saved.isEmpty()) {
            throw new DataSourceException(String.format(Constants.ERROR_STEP_REFUSED, step));
        }
    }

    public Optional<Refund> refundPayment(Long bookingId, String reason, LocalDateTime now) {
        Booking booking = read(Booking.class, bookingId).orElse(null);
        Optional<Refund> refund = paymentService.refundPayment(booking, reason, now);
        if (refund.isEmpty()) {
            return refund;
        }
        refund.get().setId(null);
        Optional<Refund> saved = crud(EntityCatalog.REFUND).insert(refund.get());
        if (saved.isPresent()) {
            required(crud(EntityCatalog.PAYMENT).modify(booking.getPayment()), "payment");
        }
        return saved;
    }

    public Optional<PromoCode> createPromoCode(String code, int discountPercent, LocalDate validFrom, LocalDate validTo) {
        Optional<PromoCode> created = promoCodeService.createPromoCode(readAll(PromoCode.class), code, discountPercent,
                validFrom, validTo);
        created.ifPresent(promoCode -> promoCode.setId(null));
        return created.flatMap(crud(EntityCatalog.PROMO_CODE)::insert);
    }

    public Optional<PromoCode> deactivatePromoCode(String code) {
        return promoCodeService.deactivatePromoCode(readAll(PromoCode.class), code)
                .flatMap(crud(EntityCatalog.PROMO_CODE)::modify);
    }

    public Optional<Review> leaveReview(Long bookingId, int rating, String comment, LocalDateTime now) {
        Booking booking = read(Booking.class, bookingId).orElse(null);
        Optional<Booking> completed = bookingService.completeBooking(booking, now);
        Optional<Review> review = reviewService.leaveReview(booking, rating, comment, now);
        review.ifPresent(created -> created.setId(null));
        Optional<Review> saved = review.flatMap(crud(EntityCatalog.REVIEW)::insert);
        if (saved.isPresent() && completed.isPresent()) {
            required(crud(EntityCatalog.BOOKING).modify(completed.get()), "booking");
        }
        return saved;
    }

    public List<Booking> completeFinishedBookings(LocalDateTime now) {
        List<Booking> completed = new ArrayList<>();
        for (Booking booking : readAll(Booking.class)) {
            bookingService.completeBooking(booking, now)
                    .flatMap(crud(EntityCatalog.BOOKING)::modify)
                    .ifPresent(completed::add);
        }
        log.info("completeFinishedBookings[0]: completed = " + completed.size());
        return completed;
    }

    public List<Notification> sendReminders(LocalDateTime now) {
        List<Notification> sent = new ArrayList<>();
        if (now == null) {
            log.error("sendReminders[0]: now is null");
            return sent;
        }
        EntityGraph data = new EntityGraph(storage);
        for (Booking booking : data.all(Booking.class)) {
            if (notificationService.needsReminder(booking, now)) {
                Notification reminder = notificationService.createNotification(NotificationType.BOOKING_REMINDER,
                        booking, now);
                if (!isAlreadySent(data, reminder)) {
                    crud(EntityCatalog.NOTIFICATION).insert(reminder).ifPresent(sent::add);
                }
            }
        }
        log.info("sendReminders[1]: sent = " + sent.size());
        return sent;
    }

    private boolean isAlreadySent(EntityGraph data, Notification reminder) {
        return data.all(Notification.class).stream()
                .anyMatch(notification -> reminder.getMessage().equals(notification.getMessage()));
    }

    private void sendNotification(NotificationType type, Booking booking, LocalDateTime now) {
        Notification notification = notificationService.createNotification(type, booking, now);
        required(crud(EntityCatalog.NOTIFICATION).insert(notification), "notification");
    }
}