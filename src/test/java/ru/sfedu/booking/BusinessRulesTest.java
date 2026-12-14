package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.model.users.UserStatus;

/**
 * Ошибки бизнес-логики, найденные при проверке проекта.
 */
public class BusinessRulesTest extends ClientFixture {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 2, 14, 0);

    private Booking book() {
        return api.createBooking(bookings, alice, blueRoom, START, START.plusHours(1), 3, now).orElseThrow();
    }

    @Test
    public void testBlockedClientCannotBook() {
        alice.setStatus(UserStatus.BLOCKED);
        Assert.assertFalse(api.createBooking(bookings, alice, blueRoom, START, START.plusHours(1), 3, now).isPresent());
    }

    @Test
    public void testZeroPriceBookingIsRefused() {
        Assert.assertFalse(api.createBooking(bookings, alice, blueRoom, START, START.plusSeconds(30), 3, now).isPresent());
    }

    @Test
    public void testChangeInClosedRoomIsRefused() {
        Booking booking = book();
        blueRoom.setStatus(RoomStatus.MAINTENANCE);
        Assert.assertFalse(api.extendBooking(bookings, booking, 1, now).isPresent());
        Assert.assertEquals(START.plusHours(1), booking.getEndTime());
    }

    @Test
    public void testCopyOfBookingDoesNotConflictWithItself() {
        Booking booking = book();
        Booking copy = new Booking();
        copy.setId(booking.getId());
        copy.setRoom(booking.getRoom());
        copy.setStatus(BookingStatus.PENDING);
        copy.setStartTime(booking.getStartTime());
        copy.setEndTime(booking.getEndTime());
        Assert.assertTrue(api.extendBooking(bookings, copy, 1, now).isPresent());
    }

    @Test
    public void testPayAfterStartIsRefused() {
        Booking booking = book();
        Assert.assertFalse(api.payBooking(payments, booking, PaymentMethod.CARD, null, START).isPresent());
        Assert.assertTrue(api.payBooking(payments, booking, PaymentMethod.CARD, null, START.minusMinutes(1)).isPresent());
    }

    @Test
    public void testRefundOfFreeBookingIsRefused() {
        Booking booking = book();
        PromoCode free = api.createPromoCode(promoCodes, "FREE", 100, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31)).orElseThrow();
        api.payBooking(payments, booking, PaymentMethod.CARD, free, now).orElseThrow();
        api.cancelBooking(booking, "Не нужно", now).orElseThrow();
        Assert.assertFalse(api.refundPayment(booking, "Не нужно", now).isPresent());
    }

    @Test
    public void testRoomRateRoundedToZeroIsRefused() {
        Assert.assertFalse(api.addRoom(rooms, newRoom("Tiny", 2, "0.001"), now).isPresent());
        Assert.assertEquals(new BigDecimal("0.01"),
                api.addRoom(rooms, newRoom("Small", 2, "0.005"), now).orElseThrow().getHourlyRate());
    }
}