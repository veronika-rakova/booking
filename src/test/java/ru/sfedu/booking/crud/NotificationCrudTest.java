package ru.sfedu.booking.crud;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class NotificationCrudTest extends CrudTestBase<Notification, Long> {

    @Override
    protected CrudService<Notification, Long> crud() {
        return api.notifications();
    }

    @Override
    protected EntitySettings<Notification, Long> settings() {
        return EntityCatalog.NOTIFICATION;
    }

    @Override
    protected Notification newEntity() {
        return entities.newNotification(entities.savedClient());
    }

    @Override
    protected void change(Notification entity) {
        entity.setRead(true);
    }

    @Override
    protected void spoil(Notification entity) {
        entity.setMessage("");
    }

    @Test
    public void testCreateForMissingUser() {
        Client client = entities.newClient();
        client.setId(999L);
        Assert.assertFalse(crud().create(entities.newNotification(client)).isPresent());
    }
}