package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;

public class BookingOperationsTest extends ClientFixture {

    @Test
    public void testCreateBookingSuccess() {
        Optional<Booking> result = api.createBooking(bookings, alice, greenRoom,
                LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 11, 30), 3, now);
        System.out.println("Created booking: id = " + result.map(Booking::getId).orElse(null)
                + ", price = " + result.map(Booking::getTotalPrice).orElse(null));
        Assert.assertTrue(result.isPresent());
        Booking booking = result.get();
        Assert.assertEquals(Long.valueOf(4L), booking.getId());
        Assert.assertEquals(new BigDecimal("750.00"), booking.getTotalPrice());
        Assert.assertEquals(BookingStatus.PENDING, booking.getStatus());
        Assert.assertTrue(bookings.contains(booking));
        Assert.assertTrue(alice.getBookings().contains(booking));
    }

    @Test
    public void testCreateBookingTimeOverlap() {
        Optional<Booking> result = api.createBooking(bookings, alice, blueRoom,
                LocalDateTime.of(2026, 12, 3, 10, 30), LocalDateTime.of(2026, 12, 3, 12, 0), 2, now);
        System.out.println("Overlapping booking created: " + result.isPresent());
        Assert.assertFalse(result.isPresent());
        Assert.assertEquals(3, bookings.size());
    }

    @Test
    public void testCreateBookingRightAfterExistingIsAllowed() {
        Optional<Booking> result = api.createBooking(bookings, alice, blueRoom,
                LocalDateTime.of(2026, 12, 3, 11, 0), LocalDateTime.of(2026, 12, 3, 12, 0), 2, now);
        System.out.println("Booking right after existing created: " + result.isPresent());
        Assert.assertTrue(result.isPresent());
    }

    @Test
    public void testCreateBookingOutsideSlotsOrInactiveSlot() {
        Optional<Booking> evening = api.createBooking(bookings, alice, blueRoom,
                LocalDateTime.of(2026, 12, 2, 17, 0), LocalDateTime.of(2026, 12, 2, 19, 0), 2, now);
        Optional<Booking> saturday = api.createBooking(bookings, alice, blueRoom,
                LocalDateTime.of(2026, 12, 5, 11, 0), LocalDateTime.of(2026, 12, 5, 12, 0), 2, now);
        System.out.println("Evening booking: " + evening.isPresent() + ", saturday booking: " + saturday.isPresent());
        Assert.assertFalse(evening.isPresent());
        Assert.assertFalse(saturday.isPresent());
    }

    @Test
    public void testCreateBookingInvalidInput() {
        Optional<Booking> past = api.createBooking(bookings, alice, greenRoom,
                LocalDateTime.of(2026, 11, 30, 10, 0), LocalDateTime.of(2026, 11, 30, 11, 0), 2, now);
        Optional<Booking> reversed = api.createBooking(bookings, alice, greenRoom,
                LocalDateTime.of(2026, 12, 2, 12, 0), LocalDateTime.of(2026, 12, 2, 11, 0), 2, now);
        Optional<Booking> tooMany = api.createBooking(bookings, alice, greenRoom,
                LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 11, 0), 5, now);
        Optional<Booking> nullClient = api.createBooking(bookings, null, greenRoom,
                LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 11, 0), 2, now);
        System.out.println("past = " + past.isPresent() + ", reversed = " + reversed.isPresent()
                + ", tooMany = " + tooMany.isPresent() + ", nullClient = " + nullClient.isPresent());
        Assert.assertFalse(past.isPresent());
        Assert.assertFalse(reversed.isPresent());
        Assert.assertFalse(tooMany.isPresent());
        Assert.assertFalse(nullClient.isPresent());
        Assert.assertEquals(3, bookings.size());
    }

    @Test
    public void testCreateBookingRoomInMaintenance() {
        Optional<Booking> result = api.createBooking(bookings, alice, redRoom,
                LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 11, 0), 2, now);
        System.out.println("Booking of room in maintenance created: " + result.isPresent());
        Assert.assertFalse(result.isPresent());
    }

    @Test
    public void testRepeatBookingSuccess() {
        Optional<Booking> result = api.repeatBooking(bookings, completedBooking,
                LocalDateTime.of(2026, 12, 7, 14, 0), now);
        System.out.println("Repeated booking: start = " + result.map(Booking::getStartTime).orElse(null)
                + ", end = " + result.map(Booking::getEndTime).orElse(null));
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(LocalDateTime.of(2026, 12, 7, 16, 0), result.get().getEndTime());
        Assert.assertSame(blueRoom, result.get().getRoom());
        Assert.assertSame(alice, result.get().getClient());
        Assert.assertEquals(new BigDecimal("2000.00"), result.get().getTotalPrice());
    }

    @Test
    public void testRepeatBookingConflictAndNull() {
        Optional<Booking> conflict = api.repeatBooking(bookings, completedBooking,
                LocalDateTime.of(2026, 12, 3, 9, 0), now);
        Optional<Booking> nullOriginal = api.repeatBooking(bookings, null, LocalDateTime.of(2026, 12, 7, 14, 0), now);
        System.out.println("Conflict repeat: " + conflict.isPresent() + ", null original: " + nullOriginal.isPresent());
        Assert.assertFalse(conflict.isPresent());
        Assert.assertFalse(nullOriginal.isPresent());
    }

    @Test
    public void testChangeBookingSuccess() {
        Booking booking = api.createBooking(bookings, alice, greenRoom,
                LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 11, 0), 2, now).get();
        Optional<Booking> result = api.changeBooking(bookings, booking,
                LocalDateTime.of(2026, 12, 2, 10, 30), LocalDateTime.of(2026, 12, 2, 12, 30), now);
        System.out.println("Changed booking: start = " + booking.getStartTime() + ", price = " + booking.getTotalPrice());
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(LocalDateTime.of(2026, 12, 2, 10, 30), booking.getStartTime());
        Assert.assertEquals(new BigDecimal("1000.00"), booking.getTotalPrice());
    }

    @Test
    public void testChangeBookingNotPendingOrOverlap() {
        Optional<Booking> confirmed = api.changeBooking(bookings, confirmedBooking,
                LocalDateTime.of(2026, 12, 4, 10, 0), LocalDateTime.of(2026, 12, 4, 11, 0), now);
        Booking pending = api.createBooking(bookings, alice, blueRoom,
                LocalDateTime.of(2026, 12, 3, 13, 0), LocalDateTime.of(2026, 12, 3, 14, 0), 2, now).get();
        Optional<Booking> overlap = api.changeBooking(bookings, pending,
                LocalDateTime.of(2026, 12, 3, 10, 0), LocalDateTime.of(2026, 12, 3, 11, 0), now);
        System.out.println("Confirmed changed: " + confirmed.isPresent() + ", overlap changed: " + overlap.isPresent());
        Assert.assertFalse(confirmed.isPresent());
        Assert.assertFalse(overlap.isPresent());
        Assert.assertEquals(LocalDateTime.of(2026, 12, 3, 13, 0), pending.getStartTime());
    }

    @Test
    public void testExtendBookingSuccess() {
        Booking booking = api.createBooking(bookings, alice, greenRoom,
                LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 11, 0), 2, now).get();
        Optional<Booking> result = api.extendBooking(bookings, booking, 2, now);
        System.out.println("Extended booking: end = " + booking.getEndTime() + ", price = " + booking.getTotalPrice());
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(LocalDateTime.of(2026, 12, 2, 13, 0), booking.getEndTime());
        Assert.assertEquals(new BigDecimal("1500.00"), booking.getTotalPrice());
    }

    @Test
    public void testExtendBookingBeyondSlotOrZeroHours() {
        Booking booking = api.createBooking(bookings, alice, blueRoom,
                LocalDateTime.of(2026, 12, 2, 16, 0), LocalDateTime.of(2026, 12, 2, 17, 0), 2, now).get();
        Optional<Booking> beyond = api.extendBooking(bookings, booking, 2, now);
        Optional<Booking> zero = api.extendBooking(bookings, booking, 0, now);
        System.out.println("Extended beyond slot: " + beyond.isPresent() + ", zero hours: " + zero.isPresent());
        Assert.assertFalse(beyond.isPresent());
        Assert.assertFalse(zero.isPresent());
        Assert.assertEquals(LocalDateTime.of(2026, 12, 2, 17, 0), booking.getEndTime());
    }

    @Test
    public void testCancelBookingSuccess() {
        Optional<Booking> result = api.cancelBooking(confirmedBooking, "Plans changed", now);
        System.out.println("Cancelled booking: status = " + confirmedBooking.getStatus()
                + ", reason = " + confirmedBooking.getCancellationReason());
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(BookingStatus.CANCELLED, confirmedBooking.getStatus());
        Assert.assertEquals(now, confirmedBooking.getCancelledAt());
        Assert.assertEquals("Plans changed", confirmedBooking.getCancellationReason());
    }

    @Test
    public void testCancelBookingAlreadyCancelledOrCompleted() {
        Optional<Booking> cancelled = api.cancelBooking(cancelledBooking, "Again", now);
        Optional<Booking> completed = api.cancelBooking(completedBooking, "Too late", now);
        System.out.println("Cancel cancelled: " + cancelled.isPresent() + ", cancel completed: " + completed.isPresent());
        Assert.assertFalse(cancelled.isPresent());
        Assert.assertFalse(completed.isPresent());
        Assert.assertEquals(BookingStatus.COMPLETED, completedBooking.getStatus());
    }

    @Test
    public void testCancelBookingAlreadyStarted() {
        LocalDateTime duringBooking = LocalDateTime.of(2026, 12, 3, 10, 30);
        Optional<Booking> result = api.cancelBooking(confirmedBooking, "Late", duringBooking);
        System.out.println("Cancel started booking: " + result.isPresent());
        Assert.assertFalse(result.isPresent());
        Assert.assertEquals(BookingStatus.CONFIRMED, confirmedBooking.getStatus());
    }
}