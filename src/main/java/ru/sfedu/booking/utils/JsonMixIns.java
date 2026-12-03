package ru.sfedu.booking.utils;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.User;

public final class JsonMixIns {

    private JsonMixIns() {
    }

    public static void register(ObjectMapper mapper) {
        mapper.addMixIn(User.class, UserMixIn.class);
        mapper.addMixIn(Client.class, ClientMixIn.class);
        mapper.addMixIn(Booking.class, BookingMixIn.class);
        mapper.addMixIn(Payment.class, PaymentMixIn.class);
        mapper.addMixIn(Refund.class, RefundMixIn.class);
        mapper.addMixIn(Invoice.class, InvoiceMixIn.class);
        mapper.addMixIn(Review.class, ReviewMixIn.class);
        mapper.addMixIn(Room.class, RoomMixIn.class);
        mapper.addMixIn(AvailabilitySlot.class, AvailabilitySlotMixIn.class);
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY,
            property = Constants.JSON_USER_TYPE_PROPERTY)
    @JsonSubTypes({
            @JsonSubTypes.Type(value = Client.class, name = Constants.JSON_USER_TYPE_CLIENT),
            @JsonSubTypes.Type(value = Admin.class, name = Constants.JSON_USER_TYPE_ADMIN)
    })
    private abstract static class UserMixIn {
    }

    private abstract static class ClientMixIn {
        @JsonIgnoreProperties({Constants.JSON_FIELD_CLIENT})
        private List<Booking> bookings;
    }

    private abstract static class BookingMixIn {
        @JsonIgnoreProperties({Constants.JSON_FIELD_BOOKINGS})
        private Client client;
        @JsonManagedReference(Constants.JSON_REF_BOOKING_PAYMENT)
        private Payment payment;
        @JsonManagedReference(Constants.JSON_REF_BOOKING_REVIEW)
        private Review review;
    }

    private abstract static class PaymentMixIn {
        @JsonBackReference(Constants.JSON_REF_BOOKING_PAYMENT)
        private Booking booking;
        @JsonManagedReference(Constants.JSON_REF_PAYMENT_REFUND)
        private Refund refund;
        @JsonManagedReference(Constants.JSON_REF_PAYMENT_INVOICE)
        private Invoice invoice;
    }

    private abstract static class RefundMixIn {
        @JsonBackReference(Constants.JSON_REF_PAYMENT_REFUND)
        private Payment payment;
    }

    private abstract static class InvoiceMixIn {
        @JsonBackReference(Constants.JSON_REF_PAYMENT_INVOICE)
        private Payment payment;
    }

    private abstract static class ReviewMixIn {
        @JsonBackReference(Constants.JSON_REF_BOOKING_REVIEW)
        private Booking booking;
    }

    private abstract static class RoomMixIn {
        @JsonManagedReference(Constants.JSON_REF_ROOM_SLOTS)
        private List<AvailabilitySlot> slots;
    }

    private abstract static class AvailabilitySlotMixIn {
        @JsonBackReference(Constants.JSON_REF_ROOM_SLOTS)
        private Room room;
    }
}