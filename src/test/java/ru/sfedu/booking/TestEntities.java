package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.notifications.NotificationType;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PaymentStatus;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.UserStatus;

/**
 * Готовит правильные объекты для тестов. Методы new… создают объект без id, методы saved… ещё и сохраняют его.
 */
public class TestEntities {

    /** Вторник, 9 утра. */
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

    private final BookingClient api;
    private int number;

    public TestEntities(BookingClient api) {
        this.api = api;
    }

    public Client newClient() {
        number++;
        Client client = new Client();
        client.setEmail("client" + number + "@example.com");
        client.setPasswordHash("secret-hash");
        client.setFirstName("Анна");
        client.setPreferredPaymentMethod(PaymentMethod.CARD);
        client.setStatus(UserStatus.ACTIVE);
        client.setRegisteredAt(NOW);
        client.setDateOfBirth(LocalDate.of(2000, 1, 15));
        return client;
    }

    public Client savedClient() {
        return api.clients().create(newClient()).orElseThrow();
    }

    public Admin newAdmin() {
        number++;
        Admin admin = new Admin();
        admin.setEmail("admin" + number + "@example.com");
        admin.setAdminLevel(1);
        admin.setDepartment("IT");
        return admin;
    }

    public Room newRoom() {
        number++;
        Room room = new Room();
        room.setName("Комната " + number);
        room.setCapacity(10);
        room.setFloor(2);
        room.setHourlyRate(new BigDecimal("1000.00"));
        room.setStatus(RoomStatus.AVAILABLE);
        room.setAreaSqm(25.5);
        room.setHasProjector(true);
        room.setCreatedAt(NOW);
        return room;
    }

    public Room savedRoom() {
        return api.rooms().create(newRoom()).orElseThrow();
    }

    /** Сохранённое помещение, открытое каждый день с 9 до 18. */
    public Room savedOpenRoom() {
        Room room = newRoom();
        for (DayOfWeek day : DayOfWeek.values()) {
            room.getSlots().add(newSlot(room, day));
        }
        return api.addRoom(room, NOW).orElseThrow();
    }

    public AvailabilitySlot newSlot(Room room, DayOfWeek day) {
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setRoom(room);
        slot.setDayOfWeek(day);
        slot.setOpenTime(LocalTime.of(9, 0));
        slot.setCloseTime(LocalTime.of(18, 0));
        slot.setActive(true);
        return slot;
    }

    public Booking newBooking(Client client, Room room) {
        Booking booking = new Booking();
        booking.setClient(client);
        booking.setRoom(room);
        booking.setStartTime(NOW.plusDays(1));
        booking.setEndTime(NOW.plusDays(1).plusHours(2));
        booking.setAttendeesCount(3);
        booking.setTotalPrice(new BigDecimal("2000.00"));
        booking.setStatus(BookingStatus.PENDING);
        booking.setCreatedAt(NOW);
        return booking;
    }

    public Booking savedBooking() {
        return api.bookings().create(newBooking(savedClient(), savedRoom())).orElseThrow();
    }

    public Payment newPayment(Booking booking) {
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(new BigDecimal("2000.00"));
        payment.setMethod(PaymentMethod.CARD);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(NOW);
        payment.setTransactionId("TX-1");
        return payment;
    }

    public Payment savedPayment() {
        return api.payments().create(newPayment(savedBooking())).orElseThrow();
    }

    public Invoice newInvoice(Payment payment) {
        number++;
        Invoice invoice = new Invoice();
        invoice.setPayment(payment);
        invoice.setNumber("INV-TEST-" + number);
        invoice.setTotalAmount(payment.getAmount());
        invoice.setIssuedAt(NOW);
        invoice.setPaid(true);
        return invoice;
    }

    public Refund newRefund(Payment payment) {
        Refund refund = new Refund();
        refund.setPayment(payment);
        refund.setAmount(payment.getAmount());
        refund.setReason("Отмена");
        refund.setCreatedAt(NOW);
        return refund;
    }

    public Review newReview(Booking booking) {
        Review review = new Review();
        review.setBooking(booking);
        review.setRating(5);
        review.setComment("Отлично");
        review.setCreatedAt(NOW);
        return review;
    }

    public PromoCode newPromoCode() {
        number++;
        PromoCode promoCode = new PromoCode();
        promoCode.setCode("SALE" + number);
        promoCode.setDiscountPercent(10);
        promoCode.setValidFrom(NOW.toLocalDate());
        promoCode.setValidTo(NOW.toLocalDate().plusDays(30));
        promoCode.setActive(true);
        return promoCode;
    }

    public Notification newNotification(Client client) {
        Notification notification = new Notification();
        notification.setUser(client);
        notification.setType(NotificationType.BOOKING_REMINDER);
        notification.setMessage("Завтра встреча");
        notification.setCreatedAt(NOW);
        return notification;
    }
}