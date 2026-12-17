package ru.sfedu.booking;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Client;

public class EntityLinksTest extends StorageTestBase {

    @Test
    public void testBookingWithAllLinks() {
        Booking booking = entities.savedBooking();
        PromoCode promoCode = api.promoCodes().create(entities.newPromoCode()).orElseThrow();
        Payment payment = entities.newPayment(booking);
        payment.setPromoCode(promoCode);
        api.payments().create(payment).orElseThrow();
        Invoice invoice = api.invoices().create(entities.newInvoice(payment)).orElseThrow();
        Refund refund = api.refunds().create(entities.newRefund(payment)).orElseThrow();
        api.reviews().create(entities.newReview(booking)).orElseThrow();

        Booking found = api.bookings().findById(booking.getId()).orElseThrow();
        Assert.assertEquals(booking.getClient().getEmail(), found.getClient().getEmail());
        Assert.assertEquals(booking.getRoom().getName(), found.getRoom().getName());
        Assert.assertEquals(5, found.getReview().getRating());
        Assert.assertEquals(promoCode.getCode(), found.getPayment().getPromoCode().getCode());
        Assert.assertEquals(invoice.getNumber(), found.getPayment().getInvoice().getNumber());
        Assert.assertSame(found, found.getPayment().getBooking());

        Refund foundRefund = api.refunds().findById(refund.getId()).orElseThrow();
        Assert.assertEquals(booking.getClient().getEmail(), foundRefund.getPayment().getBooking().getClient().getEmail());
        Assert.assertEquals(payment.getId(), api.invoices().findById(invoice.getId()).orElseThrow().getPayment().getId());
    }

    @Test
    public void testClientWithBookings() {
        Booking booking = entities.savedBooking();
        api.payments().create(entities.newPayment(booking)).orElseThrow();
        Client found = api.clients().findById(booking.getClient().getId()).orElseThrow();
        Assert.assertEquals(1, found.getBookings().size());
        Assert.assertSame(found, found.getBookings().get(0).getClient());
        Assert.assertEquals(booking.getRoom().getName(), found.getBookings().get(0).getRoom().getName());
        Assert.assertNotNull(found.getBookings().get(0).getPayment());
    }

    @Test
    public void testRoomSlotAndNotification() {
        Room room = entities.savedOpenRoom();
        AvailabilitySlot slot = api.slots().findById(room.getSlots().get(0).getId()).orElseThrow();
        Assert.assertEquals(room.getName(), slot.getRoom().getName());
        Assert.assertEquals(7, slot.getRoom().getSlots().size());
        Client client = entities.savedClient();
        Long notificationId = api.notifications().create(entities.newNotification(client)).orElseThrow().getId();
        Assert.assertEquals(client.getEmail(),
                api.notifications().findById(notificationId).orElseThrow().getUser().getEmail());
    }

    @Test
    public void testEntityWithoutLinks() {
        Booking booking = api.bookings().findById(entities.savedBooking().getId()).orElseThrow();
        Assert.assertNull(booking.getPayment());
        Assert.assertNull(booking.getReview());
        Assert.assertTrue(api.clients().findById(entities.savedClient().getId()).orElseThrow().getBookings().isEmpty());
        Assert.assertFalse(api.bookings().findById(999L).isPresent());
        Assert.assertFalse(api.admins().findById(booking.getClient().getId()).isPresent());
    }
}