package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.model.rooms.Room;

public class CreateBookingScenarioTest extends StorageTestBase {

    private static final LocalDateTime NOW = TestEntities.NOW;
    private static final LocalDateTime START = NOW.plusDays(1).withHour(10);
    private static final int ATTENDEES = 3;

    private Long clientId;
    private Room room;

    @Before
    public void initTestData() {
        clientId = entities.savedClient().getId();
        room = entities.savedOpenRoom();
    }

    private Optional<Booking> create(LocalDateTime start, LocalDateTime end) {
        return api.createBooking(clientId, room.getId(), start, end, ATTENDEES, NOW);
    }

    private void assertRefused(Optional<Booking> result) {
        Assert.assertFalse(result.isPresent());
        Assert.assertTrue(api.bookings().findAll().isEmpty());
        long faults = api.history().findAll().stream()
                .filter(content -> content.getMethodName().equals("createBooking"))
                .map(HistoryContent::getStatus)
                .filter(status -> status == HistoryStatus.FAULT)
                .count();
        Assert.assertEquals(1, faults);
    }

    @Test
    public void testCreateBooking() {
        Booking created = create(START, START.plusMinutes(90)).orElseThrow();
        Booking found = api.bookings().findById(created.getId()).orElseThrow();
        Assert.assertEquals("Цена:", new BigDecimal("1500.00"), found.getTotalPrice());
        Assert.assertEquals("Время:", Duration.ofMinutes(90), Duration.between(found.getStartTime(), found.getEndTime()));
        Assert.assertEquals("Статус:", BookingStatus.PENDING, found.getStatus());
        Assert.assertEquals("Клиент:", clientId, found.getClient().getId());
        Assert.assertEquals("Помещение:", room.getName(), found.getRoom().getName());
    }

    @Test
    public void testCreateBookingWrongPrice() {
        assertRefused(create(START, START.plusSeconds(30)));
    }

    @Test
    public void testCreateBookingWrongTime() {
        assertRefused(create(START.plusHours(2), START));
    }

    @Test
    public void testCreateBookingInPast() {
        assertRefused(create(NOW.minusDays(1), NOW.minusDays(1).plusHours(1)));
    }

    @Test
    public void testCreateBookingNullTime() {
        assertRefused(create(null, START));
    }

    @Test
    public void testCreateBookingWrongAttendees() {
        assertRefused(api.createBooking(clientId, room.getId(), START, START.plusHours(1), 0, NOW));
    }

    @Test
    public void testCreateBookingMissingClient() {
        assertRefused(api.createBooking(null, room.getId(), START, START.plusHours(1), ATTENDEES, NOW));
    }
}