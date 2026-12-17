package ru.sfedu.booking.repository;

import java.util.Optional;
import java.util.function.Function;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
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

public class EntityLoader {

    private static final Logger log = Logger.getLogger(EntityLoader.class);

    private final DataStorage storage;

    public EntityLoader(DataStorage storage) {
        this.storage = storage;
    }

    public <T> Optional<T> find(Class<T> type, Long id) {
        Optional<T> found = storage.repository(type).findById(id);
        found.ifPresent(this::link);
        log.debug("find[0]: " + type.getSimpleName() + " id = " + id + ", found = " + found.isPresent());
        return found;
    }

    private void link(Object entity) {
        if (entity instanceof Room room) {
            linkSlots(room);
        } else if (entity instanceof Client client) {
            linkBookings(client, null);
        } else if (entity instanceof Booking booking) {
            linkOwners(booking);
            linkPaymentAndReview(booking);
        } else if (entity instanceof Payment payment) {
            payment.setBooking(load(Booking.class, payment.getBooking(), Booking::getId));
            linkDocuments(payment);
        } else if (entity instanceof AvailabilitySlot slot) {
            slot.setRoom(load(Room.class, slot.getRoom(), Room::getId));
        } else if (entity instanceof Invoice invoice) {
            invoice.setPayment(load(Payment.class, invoice.getPayment(), Payment::getId));
        } else if (entity instanceof Refund refund) {
            refund.setPayment(load(Payment.class, refund.getPayment(), Payment::getId));
        } else if (entity instanceof Review review) {
            review.setBooking(load(Booking.class, review.getBooking(), Booking::getId));
        } else if (entity instanceof Notification notification) {
            notification.setUser(read(User.class, notification.getUser(), User::getId));
        }
    }

    private void linkSlots(Room room) {
        for (AvailabilitySlot slot : storage.repository(AvailabilitySlot.class)
                .findByField(Constants.REF_ROOM, room.getId())) {
            slot.setRoom(room);
            room.getSlots().add(slot);
        }
    }

    private void linkBookings(Client client, Booking loaded) {
        for (Booking booking : storage.repository(Booking.class).findByField(Constants.REF_CLIENT, client.getId())) {
            if (loaded != null && loaded.getId().equals(booking.getId())) {
                client.getBookings().add(loaded);
            } else {
                booking.setClient(client);
                booking.setRoom(load(Room.class, booking.getRoom(), Room::getId));
                linkPaymentAndReview(booking);
                client.getBookings().add(booking);
            }
        }
    }

    private void linkOwners(Booking booking) {
        booking.setRoom(load(Room.class, booking.getRoom(), Room::getId));
        booking.setClient(read(Client.class, booking.getClient(), Client::getId));
        if (booking.getClient() != null) {
            linkBookings(booking.getClient(), booking);
        }
    }

    private void linkPaymentAndReview(Booking booking) {
        for (Payment payment : storage.repository(Payment.class).findByField(Constants.REF_BOOKING, booking.getId())) {
            payment.setBooking(booking);
            linkDocuments(payment);
            booking.setPayment(payment);
        }
        for (Review review : storage.repository(Review.class).findByField(Constants.REF_BOOKING, booking.getId())) {
            review.setBooking(booking);
            booking.setReview(review);
        }
    }

    private void linkDocuments(Payment payment) {
        payment.setPromoCode(read(PromoCode.class, payment.getPromoCode(), PromoCode::getId));
        for (Invoice invoice : storage.repository(Invoice.class).findByField(Constants.REF_PAYMENT, payment.getId())) {
            invoice.setPayment(payment);
            payment.setInvoice(invoice);
        }
        for (Refund refund : storage.repository(Refund.class).findByField(Constants.REF_PAYMENT, payment.getId())) {
            refund.setPayment(payment);
            payment.setRefund(refund);
        }
    }

    private <T> T load(Class<T> type, T reference, Function<T, Long> idGetter) {
        return reference == null ? null : find(type, idGetter.apply(reference)).orElse(null);
    }

    private <T> T read(Class<T> type, T reference, Function<T, Long> idGetter) {
        return reference == null ? null : storage.repository(type).findById(idGetter.apply(reference)).orElse(null);
    }
}