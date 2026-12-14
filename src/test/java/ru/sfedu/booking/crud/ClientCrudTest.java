package ru.sfedu.booking.crud;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class ClientCrudTest extends CrudTestBase<Client, Long> {

    @Override
    protected CrudService<Client, Long> crud() {
        return api.clients();
    }

    @Override
    protected EntitySettings<Client, Long> settings() {
        return EntityCatalog.CLIENT;
    }

    @Override
    protected Client newEntity() {
        return entities.newClient();
    }

    @Override
    protected void change(Client entity) {
        entity.setCompanyName("ООО Ромашка");
    }

    @Override
    protected void spoil(Client entity) {
        entity.setEmail("not-an-email");
    }

    @Test
    public void testCreateDuplicateEmail() {
        Client first = saved();
        Client second = newEntity();
        second.setEmail(first.getEmail());
        Assert.assertFalse(crud().create(second).isPresent());
    }

    @Test
    public void testEmailIsUniqueAmongAdminsToo() {
        Client client = saved();
        Admin admin = entities.newAdmin();
        admin.setEmail(client.getEmail());
        Assert.assertFalse(api.admins().create(admin).isPresent());
    }

    @Test
    public void testDeleteClientWithBookingIsRefused() {
        Booking booking = entities.savedBooking();
        Assert.assertFalse(crud().delete(booking.getClient().getId()));
        Assert.assertTrue(crud().findById(booking.getClient().getId()).isPresent());
    }

    @Test
    public void testDeleteClientWithNotifications() {
        Client client = saved();
        api.notifications().create(entities.newNotification(client));
        Assert.assertTrue(crud().delete(client.getId()));
        Assert.assertTrue(api.notifications().findAll().isEmpty());
    }
}