package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.service.RoomService;

public class StoredReadsTest extends StorageTestBase {

    private static final LocalDateTime NOW = TestEntities.NOW;
    private static final LocalDate DAY = NOW.toLocalDate().plusDays(1);

    private Booking booked() {
        return api.createBooking(entities.savedClient().getId(), entities.savedOpenRoom().getId(),
                DAY.atTime(10, 0), DAY.atTime(12, 0), 3, NOW).orElseThrow();
    }

    @Test
    public void testStatistics() {
        Booking booking = booked();
        api.payBooking(booking.getId(), PaymentMethod.SBP, null, NOW).orElseThrow();
        Assert.assertEquals(Long.valueOf(1), api.getRoomStatistics().get(booking.getRoom().getName()));
        Assert.assertEquals(Long.valueOf(1), api.getDateStatistics().get(DAY));
        Assert.assertEquals(new BigDecimal("2000.00"), api.getPaymentStatistics().get(PaymentMethod.SBP));
    }

    @Test
    public void testStatisticsWithoutActiveBookings() {
        Booking booking = booked();
        api.cancelBooking(booking.getId(), "Перенос", NOW).orElseThrow();
        Assert.assertTrue(api.getRoomStatistics().isEmpty());
        Assert.assertTrue(api.getDateStatistics().isEmpty());
        Assert.assertTrue(api.getPaymentStatistics().isEmpty());
    }

    @Test
    public void testFilterHistory() {
        Booking booking = booked();
        Long clientId = booking.getClient().getId();
        Assert.assertEquals(1, api.filterHistoryByDates(clientId, DAY, DAY).size());
        Assert.assertEquals(1, api.filterHistoryByStatus(clientId, BookingStatus.PENDING).size());
    }

    @Test
    public void testFilterHistoryWrongArguments() {
        Long clientId = booked().getClient().getId();
        Assert.assertTrue(api.filterHistoryByDates(clientId, DAY, DAY.minusDays(1)).isEmpty());
        Assert.assertTrue(api.filterHistoryByDates(clientId, null, DAY).isEmpty());
        Assert.assertTrue(api.filterHistoryByDates(999L, DAY, DAY).isEmpty());
        Assert.assertTrue(api.filterHistoryByStatus(clientId, BookingStatus.CANCELLED).isEmpty());
        Assert.assertTrue(api.filterHistoryByStatus(clientId, null).isEmpty());
    }

    @Test
    public void testFilterAndSortRooms() {
        Room room = entities.savedOpenRoom();
        Assert.assertEquals(1, api.filterRooms(RoomService.withProjector()).size());
        Assert.assertTrue(api.filterRooms(RoomService.byMinCapacity(room.getCapacity() + 1)).isEmpty());
        Assert.assertTrue(api.filterRooms(RoomService.withWhiteboard()).isEmpty());
        Assert.assertEquals(1, api.filterRooms(null).size());
        Assert.assertEquals(1, api.sortRooms(null).size());
    }

    @Test
    public void testReadsFromEmptyStorage() {
        Assert.assertTrue(api.getAvailableRooms().isEmpty());
        Assert.assertTrue(api.sortRooms(RoomService.byName()).isEmpty());
        Assert.assertTrue(api.getRoomReviews(999L).isEmpty());
        Assert.assertTrue(api.getRoomReviews(null).isEmpty());
        Assert.assertTrue(api.getNotifications(999L).isEmpty());
        Assert.assertTrue(api.getNotifications(null).isEmpty());
        Assert.assertTrue(api.completeFinishedBookings(null).isEmpty());
    }
}