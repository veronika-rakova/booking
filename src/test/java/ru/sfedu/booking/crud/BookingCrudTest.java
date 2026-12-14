package ru.sfedu.booking.crud;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class BookingCrudTest extends CrudTestBase<Booking, Long> {

    @Override
    protected CrudService<Booking, Long> crud() {
        return api.bookings();
    }

    @Override
    protected EntitySettings<Booking, Long> settings() {
        return EntityCatalog.BOOKING;
    }

    @Override
    protected Booking newEntity() {
        return entities.newBooking(entities.savedClient(), entities.savedRoom());
    }

    @Override
    protected void change(Booking entity) {
        entity.setAttendeesCount(5);
    }

    @Override
    protected void spoil(Booking entity) {
        entity.setEndTime(entity.getStartTime());
    }

    @Test
    public void testCreateForMissingClient() {
        Client client = entities.newClient();
        client.setId(999L);
        Assert.assertFalse(crud().create(entities.newBooking(client, entities.savedRoom())).isPresent());
    }

    @Test
    public void testReadRestoresLinks() {
        Booking booking = saved();
        Booking found = crud().findById(booking.getId()).orElseThrow();
        Assert.assertEquals(booking.getRoom().getName(), found.getRoom().getName());
        Assert.assertEquals(booking.getClient().getEmail(), found.getClient().getEmail());
        Assert.assertSame(found, found.getClient().getBookings().get(0));
    }

    @Test
    public void testDeletePaidBookingIsRefused() {
        Payment payment = entities.savedPayment();
        Assert.assertFalse(crud().delete(payment.getBooking().getId()));
    }
}