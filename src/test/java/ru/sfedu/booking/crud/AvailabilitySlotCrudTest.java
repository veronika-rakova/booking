package ru.sfedu.booking.crud;

import java.time.DayOfWeek;
import java.time.LocalTime;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class AvailabilitySlotCrudTest extends CrudTestBase<AvailabilitySlot, Long> {

    @Override
    protected CrudService<AvailabilitySlot, Long> crud() {
        return api.slots();
    }

    @Override
    protected EntitySettings<AvailabilitySlot, Long> settings() {
        return EntityCatalog.SLOT;
    }

    @Override
    protected AvailabilitySlot newEntity() {
        return entities.newSlot(entities.savedRoom(), DayOfWeek.MONDAY);
    }

    @Override
    protected void change(AvailabilitySlot entity) {
        entity.setCloseTime(LocalTime.of(20, 0));
    }

    @Override
    protected void spoil(AvailabilitySlot entity) {
        entity.setCloseTime(LocalTime.of(8, 0));
    }

    @Test
    public void testCreateForMissingRoom() {
        Room room = entities.newRoom();
        Assert.assertFalse(crud().create(entities.newSlot(room, DayOfWeek.MONDAY)).isPresent());
        room.setId(999L);
        Assert.assertFalse(crud().create(entities.newSlot(room, DayOfWeek.MONDAY)).isPresent());
    }
}