package ru.sfedu.booking.repository;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.User;
import ru.sfedu.booking.repository.EntitySettings.Reference;
import ru.sfedu.booking.utils.EntityRules;

/**
 * Настройки всех сущностей. Чтобы подключить новую сущность к CRUD, достаточно описать её здесь.
 */
public final class EntityCatalog {

    public static final EntitySettings<User, Long> USER =
            new EntitySettings<>(User.class, Constants.COLLECTION_USERS, User::getId, User::setId, Long::valueOf);

    public static final EntitySettings<Client, Long> CLIENT =
            new EntitySettings<>(Client.class, Constants.COLLECTION_USERS, Client::getId, Client::setId, Long::valueOf)
                    .onlyUserType(Constants.JSON_USER_TYPE_CLIENT)
                    .derived(Constants.JSON_FIELD_BOOKINGS)
                    .unique(Constants.FIELD_EMAIL, Client::getEmail)
                    .rule("email must look like name@host.domain", client -> EntityRules.isValidEmail(client.getEmail()))
                    .rule("loyaltyPoints must be >= 0", client -> client.getLoyaltyPoints() >= 0);

    public static final EntitySettings<Admin, Long> ADMIN =
            new EntitySettings<>(Admin.class, Constants.COLLECTION_USERS, Admin::getId, Admin::setId, Long::valueOf)
                    .onlyUserType(Constants.JSON_USER_TYPE_ADMIN)
                    .unique(Constants.FIELD_EMAIL, Admin::getEmail)
                    .rule("email must look like name@host.domain", admin -> EntityRules.isValidEmail(admin.getEmail()))
                    .rule("adminLevel must be > 0", admin -> admin.getAdminLevel() > 0);

    public static final EntitySettings<Notification, Long> NOTIFICATION =
            new EntitySettings<>(Notification.class, Constants.COLLECTION_NOTIFICATIONS,
                    Notification::getId, Notification::setId, Long::valueOf)
                    .reference(new Reference<>("user", Constants.REF_USER, User.class,
                            notification -> idOf(notification.getUser(), User::getId),
                            (notification, id) -> notification.setUser(withId(new Client(), User::setId, id)), true, true))
                    .rule("type must be set", notification -> notification.getType() != null)
                    .rule("message must not be empty", notification -> EntityRules.isFilled(notification.getMessage()));

    public static final EntitySettings<Room, Long> ROOM =
            new EntitySettings<>(Room.class, Constants.COLLECTION_ROOMS, Room::getId, Room::setId, Long::valueOf)
                    .derived("slots")
                    .unique(Constants.FIELD_NAME, Room::getName)
                    .rule("name, capacity, hourlyRate and areaSqm must be valid", EntityRules::isValidRoom)
                    .rule("status must be set", room -> room.getStatus() != null);

    public static final EntitySettings<AvailabilitySlot, Long> SLOT =
            new EntitySettings<>(AvailabilitySlot.class, Constants.COLLECTION_SLOTS,
                    AvailabilitySlot::getId, AvailabilitySlot::setId, Long::valueOf)
                    .reference(new Reference<>("room", Constants.REF_ROOM, Room.class,
                            slot -> idOf(slot.getRoom(), Room::getId),
                            (slot, id) -> slot.setRoom(withId(new Room(), Room::setId, id)), true, true))
                    .rule("dayOfWeek must be set and openTime must be before closeTime", EntityRules::isValidSlot);

    public static final EntitySettings<PromoCode, Long> PROMO_CODE =
            new EntitySettings<>(PromoCode.class, Constants.COLLECTION_PROMO_CODES,
                    PromoCode::getId, PromoCode::setId, Long::valueOf)
                    .unique(Constants.FIELD_CODE, PromoCode::getCode)
                    .rule("code must not be empty", promoCode -> EntityRules.isFilled(promoCode.getCode()))
                    .rule("discountPercent must be 1..100",
                            promoCode -> EntityRules.isValidPercent(promoCode.getDiscountPercent()))
                    .rule("validFrom must not be after validTo", promoCode -> promoCode.getValidFrom() != null
                            && promoCode.getValidTo() != null
                            && !promoCode.getValidFrom().isAfter(promoCode.getValidTo()));

    public static final EntitySettings<Booking, Long> BOOKING =
            new EntitySettings<>(Booking.class, Constants.COLLECTION_BOOKINGS,
                    Booking::getId, Booking::setId, Long::valueOf)
                    .derived("payment", "review")
                    .reference(new Reference<>("client", Constants.REF_CLIENT, Client.class,
                            booking -> idOf(booking.getClient(), Client::getId),
                            (booking, id) -> booking.setClient(withId(new Client(), Client::setId, id)), true, false))
                    .reference(new Reference<>("room", Constants.REF_ROOM, Room.class,
                            booking -> idOf(booking.getRoom(), Room::getId),
                            (booking, id) -> booking.setRoom(withId(new Room(), Room::setId, id)), true, false))
                    .rule("startTime must be before endTime", booking -> booking.getStartTime() != null
                            && booking.getEndTime() != null && booking.getStartTime().isBefore(booking.getEndTime()))
                    .rule("attendeesCount must be > 0", booking -> booking.getAttendeesCount() > 0)
                    .rule("totalPrice must be >= 0", booking -> EntityRules.isNotNegative(booking.getTotalPrice()))
                    .rule("status must be set", booking -> booking.getStatus() != null);

    public static final EntitySettings<Review, Long> REVIEW =
            new EntitySettings<>(Review.class, Constants.COLLECTION_REVIEWS, Review::getId, Review::setId, Long::valueOf)
                    .reference(new Reference<>("booking", Constants.REF_BOOKING, Booking.class,
                            review -> idOf(review.getBooking(), Booking::getId),
                            (review, id) -> review.setBooking(withId(new Booking(), Booking::setId, id)), true, false))
                    .unique(Constants.REF_BOOKING, review -> idOf(review.getBooking(), Booking::getId))
                    .rule("rating must be 1..5", review -> EntityRules.isValidRating(review.getRating()));

    public static final EntitySettings<Payment, Long> PAYMENT =
            new EntitySettings<>(Payment.class, Constants.COLLECTION_PAYMENTS,
                    Payment::getId, Payment::setId, Long::valueOf)
                    .derived("invoice", "refund")
                    .reference(new Reference<>("booking", Constants.REF_BOOKING, Booking.class,
                            payment -> idOf(payment.getBooking(), Booking::getId),
                            (payment, id) -> payment.setBooking(withId(new Booking(), Booking::setId, id)), true, false))
                    .reference(new Reference<>("promoCode", Constants.REF_PROMO_CODE, PromoCode.class,
                            payment -> idOf(payment.getPromoCode(), PromoCode::getId),
                            (payment, id) -> payment.setPromoCode(withId(new PromoCode(), PromoCode::setId, id)),
                            false, false))
                    .unique(Constants.REF_BOOKING, payment -> idOf(payment.getBooking(), Booking::getId))
                    .rule("amount must be >= 0", payment -> EntityRules.isNotNegative(payment.getAmount()))
                    .rule("method and status must be set",
                            payment -> payment.getMethod() != null && payment.getStatus() != null);

    public static final EntitySettings<Invoice, Long> INVOICE =
            new EntitySettings<>(Invoice.class, Constants.COLLECTION_INVOICES,
                    Invoice::getId, Invoice::setId, Long::valueOf)
                    .reference(new Reference<>("payment", Constants.REF_PAYMENT, Payment.class,
                            invoice -> idOf(invoice.getPayment(), Payment::getId),
                            (invoice, id) -> invoice.setPayment(withId(new Payment(), Payment::setId, id)), true, false))
                    .unique(Constants.FIELD_NUMBER, Invoice::getNumber)
                    .unique(Constants.REF_PAYMENT, invoice -> idOf(invoice.getPayment(), Payment::getId))
                    .rule("number must not be empty", invoice -> EntityRules.isFilled(invoice.getNumber()))
                    .rule("totalAmount must be >= 0", invoice -> EntityRules.isNotNegative(invoice.getTotalAmount()));

    public static final EntitySettings<Refund, Long> REFUND =
            new EntitySettings<>(Refund.class, Constants.COLLECTION_REFUNDS, Refund::getId, Refund::setId, Long::valueOf)
                    .reference(new Reference<>("payment", Constants.REF_PAYMENT, Payment.class,
                            refund -> idOf(refund.getPayment(), Payment::getId),
                            (refund, id) -> refund.setPayment(withId(new Payment(), Payment::setId, id)), true, false))
                    .unique(Constants.REF_PAYMENT, refund -> idOf(refund.getPayment(), Payment::getId))
                    .rule("amount must be > 0 and not greater than payment amount", EntityRules::isValidRefund);

    public static final EntitySettings<HistoryContent, UUID> HISTORY =
            new EntitySettings<>(HistoryContent.class, Constants.COLLECTION_HISTORY,
                    HistoryContent::getId, HistoryContent::setId, number -> UUID.randomUUID())
                    .rule("className must not be empty", content -> EntityRules.isFilled(content.getClassName()))
                    .rule("methodName must not be empty", content -> EntityRules.isFilled(content.getMethodName()))
                    .rule("status must be set", content -> content.getStatus() != null);

    /** Сущности, связанные между собой по id. Client и Admin читаются вместе как User. */
    public static final List<EntitySettings<?, Long>> LINKED =
            List.of(USER, ROOM, SLOT, PROMO_CODE, BOOKING, PAYMENT, INVOICE, REFUND, REVIEW, NOTIFICATION);

    private EntityCatalog() {
    }

    private static <E> Long idOf(E entity, Function<? super E, Long> idGetter) {
        return entity == null ? null : idGetter.apply(entity);
    }

    private static <E> E withId(E entity, BiConsumer<? super E, Long> idSetter, Long id) {
        idSetter.accept(entity, id);
        return entity;
    }
}