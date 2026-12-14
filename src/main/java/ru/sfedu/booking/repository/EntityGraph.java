package ru.sfedu.booking.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.apache.log4j.Logger;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.User;

/**
 * Все данные хранилища с восстановленными связями. В хранилище связь — это id,
 * здесь по этому id подставляется настоящий объект, причём в обе стороны.
 */
public class EntityGraph {

    private static final Logger log = Logger.getLogger(EntityGraph.class);

    private final Map<Class<?>, Map<Long, Object>> records = new HashMap<>();

    /**
     * Читает все сущности и связывает их между собой.
     *
     * @param storage хранилище
     */
    public EntityGraph(DataStorage storage) {
        for (EntitySettings<?, Long> settings : EntityCatalog.LINKED) {
            read(storage, settings);
        }
        linkSlots();
        linkBookings();
        linkPayments();
        linkReviewsAndNotifications();
        log.debug("EntityGraph[0]: data is read and linked");
    }

    private <T> void read(DataStorage storage, EntitySettings<T, Long> settings) {
        Map<Long, Object> byId = new LinkedHashMap<>();
        for (T entity : storage.repository(settings.getType()).findAll()) {
            byId.put(settings.getId(entity), entity);
        }
        records.put(settings.getType(), byId);
    }

    private void linkSlots() {
        for (AvailabilitySlot slot : all(AvailabilitySlot.class)) {
            slot.setRoom(resolve(Room.class, slot.getRoom(), Room::getId));
            if (slot.getRoom() != null) {
                slot.getRoom().getSlots().add(slot);
            }
        }
    }

    private void linkBookings() {
        for (Booking booking : all(Booking.class)) {
            booking.setRoom(resolve(Room.class, booking.getRoom(), Room::getId));
            booking.setClient(resolve(Client.class, booking.getClient(), Client::getId));
            if (booking.getClient() != null) {
                booking.getClient().getBookings().add(booking);
            }
        }
    }

    private void linkPayments() {
        for (Payment payment : all(Payment.class)) {
            payment.setPromoCode(resolve(PromoCode.class, payment.getPromoCode(), PromoCode::getId));
            payment.setBooking(resolve(Booking.class, payment.getBooking(), Booking::getId));
            if (payment.getBooking() != null) {
                payment.getBooking().setPayment(payment);
            }
        }
        for (Invoice invoice : all(Invoice.class)) {
            invoice.setPayment(resolve(Payment.class, invoice.getPayment(), Payment::getId));
            if (invoice.getPayment() != null) {
                invoice.getPayment().setInvoice(invoice);
            }
        }
        for (Refund refund : all(Refund.class)) {
            refund.setPayment(resolve(Payment.class, refund.getPayment(), Payment::getId));
            if (refund.getPayment() != null) {
                refund.getPayment().setRefund(refund);
            }
        }
    }

    private void linkReviewsAndNotifications() {
        for (Review review : all(Review.class)) {
            review.setBooking(resolve(Booking.class, review.getBooking(), Booking::getId));
            if (review.getBooking() != null) {
                review.getBooking().setReview(review);
            }
        }
        for (Notification notification : all(Notification.class)) {
            notification.setUser(resolve(User.class, notification.getUser(), User::getId));
        }
    }

    private <T> T resolve(Class<T> type, T stub, Function<T, Long> idGetter) {
        if (stub == null) {
            return null;
        }
        Long id = idGetter.apply(stub);
        Optional<T> found = find(type, id);
        if (found.isEmpty()) {
            log.warn("resolve[0]: " + type.getSimpleName() + " with id " + id + " is missing, link is empty");
        }
        return found.orElse(null);
    }

    /**
     * Возвращает все объекты класса со связями.
     *
     * @param type класс сущности
     * @param <T>  класс сущности
     * @return новый список, его можно менять
     */
    public <T> List<T> all(Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Object entity : recordsOf(type).values()) {
            if (type.isInstance(entity)) {
                result.add(type.cast(entity));
            }
        }
        return result;
    }

    /**
     * Ищет объект по id.
     *
     * @param type класс сущности
     * @param id   идентификатор
     * @param <T>  класс сущности
     * @return объект со связями или пустой Optional
     */
    public <T> Optional<T> find(Class<T> type, Long id) {
        Object entity = recordsOf(type).get(id);
        return type.isInstance(entity) ? Optional.of(type.cast(entity)) : Optional.empty();
    }

    private Map<Long, Object> recordsOf(Class<?> type) {
        return User.class.isAssignableFrom(type) ? records.get(User.class) : records.get(type);
    }
}