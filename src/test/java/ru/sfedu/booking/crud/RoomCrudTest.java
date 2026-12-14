package ru.sfedu.booking.crud;

import java.math.BigDecimal;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class RoomCrudTest extends CrudTestBase<Room, Long> {

    @Override
    protected CrudService<Room, Long> crud() {
        return api.rooms();
    }

    @Override
    protected EntitySettings<Room, Long> settings() {
        return EntityCatalog.ROOM;
    }

    @Override
    protected Room newEntity() {
        return entities.newRoom();
    }

    @Override
    protected void change(Room entity) {
        entity.setCapacity(25);
    }

    @Override
    protected void spoil(Room entity) {
        entity.setHourlyRate(new BigDecimal("0.001"));
    }

    @Test
    public void testCreateDuplicateName() {
        Room first = saved();
        Room second = newEntity();
        second.setName(first.getName());
        Assert.assertFalse(crud().create(second).isPresent());
    }

    @Test
    public void testDeleteRoomWithBookingIsRefused() {
        Booking booking = entities.savedBooking();
        Assert.assertFalse(crud().delete(booking.getRoom().getId()));
        Assert.assertTrue(crud().findById(booking.getRoom().getId()).isPresent());
    }

    @Test
    public void testDeleteRoomWithSlots() {
        Room room = entities.savedOpenRoom();
        Assert.assertEquals(7, crud().findById(room.getId()).orElseThrow().getSlots().size());
        Assert.assertTrue(crud().delete(room.getId()));
        Assert.assertTrue(api.slots().findAll().isEmpty());
    }
}