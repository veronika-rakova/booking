package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.payments.PaymentStatus;
import ru.sfedu.booking.model.users.Client;

public class HistoryAndStatisticsTest extends ClientFixture {

    @Test
    public void testGetBookingHistoryNewestFirst() {
        List<Booking> history = api.getBookingHistory(bookings, alice);
        System.out.println("Alice history ids: " + ids(history));
        Assert.assertEquals(2, history.size());
        Assert.assertSame(cancelledBooking, history.get(0));
        Assert.assertSame(completedBooking, history.get(1));
    }

    @Test
    public void testGetBookingHistoryClientWithoutBookingsAndNull() {
        Client carol = new Client();
        carol.setId(3L);
        List<Booking> empty = api.getBookingHistory(bookings, carol);
        List<Booking> nullClient = api.getBookingHistory(bookings, null);
        System.out.println("Carol history: " + empty.size() + ", null client history: " + nullClient.size());
        Assert.assertTrue(empty.isEmpty());
        Assert.assertTrue(nullClient.isEmpty());
    }

    @Test
    public void testFilterHistoryByDatesInclusive() {
        List<Booking> result = api.filterHistoryByDates(bookings, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 25));
        System.out.println("Bookings from 20.11 to 25.11: " + ids(result));
        Assert.assertEquals(2, result.size());
        Assert.assertFalse(result.contains(confirmedBooking));
    }

    @Test
    public void testFilterHistoryByDatesWrongOrderOrEmpty() {
        List<Booking> wrongOrder = api.filterHistoryByDates(bookings, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1));
        List<Booking> noMatches = api.filterHistoryByDates(bookings, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        System.out.println("Wrong order: " + wrongOrder.size() + ", year 2025: " + noMatches.size());
        Assert.assertTrue(wrongOrder.isEmpty());
        Assert.assertTrue(noMatches.isEmpty());
    }

    @Test
    public void testFilterHistoryByStatus() {
        List<Booking> cancelled = api.filterHistoryByStatus(bookings, BookingStatus.CANCELLED);
        List<Booking> pending = api.filterHistoryByStatus(bookings, BookingStatus.PENDING);
        List<Booking> nullStatus = api.filterHistoryByStatus(bookings, null);
        System.out.println("Cancelled: " + ids(cancelled) + ", pending: " + ids(pending) + ", null status: " + nullStatus.size());
        Assert.assertEquals(1, cancelled.size());
        Assert.assertSame(cancelledBooking, cancelled.get(0));
        Assert.assertTrue(pending.isEmpty());
        Assert.assertTrue(nullStatus.isEmpty());
    }

    @Test
    public void testGetBookingDetails() {
        Optional<String> details = api.getBookingDetails(bookings, 2L);
        System.out.println("Details: " + details.orElse("not found"));
        Assert.assertTrue(details.isPresent());
        Assert.assertTrue(details.get().contains("Booking #2"));
        Assert.assertTrue(details.get().contains("room = Green"));
        Assert.assertTrue(details.get().contains("status = CANCELLED"));
        Assert.assertTrue(details.get().contains("cancellationReason = Meeting moved"));
    }

    @Test
    public void testGetBookingDetailsNotFound() {
        Optional<String> details = api.getBookingDetails(bookings, 42L);
        System.out.println("Details of booking 42 found: " + details.isPresent());
        Assert.assertFalse(details.isPresent());
    }

    @Test
    public void testExportHistoryToCsv() {
        List<String> csv = api.exportHistoryToCsv(api.getBookingHistory(bookings, alice));
        csv.forEach(System.out::println);
        Assert.assertEquals(3, csv.size());
        Assert.assertEquals("id;room;start;end;totalPrice;status;paymentStatus", csv.get(0));
        Assert.assertEquals("2;Green;2026-11-25 14:00;2026-11-25 15:00;500.00;CANCELLED;", csv.get(1));
        Assert.assertEquals("1;Blue;2026-11-20 10:00;2026-11-20 12:00;2000.00;COMPLETED;PAID", csv.get(2));
    }

    @Test
    public void testExportHistoryToCsvEscapingAndEmpty() {
        blueRoom.setName("Blue; big");
        List<String> escaped = api.exportHistoryToCsv(List.of(completedBooking));
        List<String> empty = api.exportHistoryToCsv(new ArrayList<>());
        List<String> nullHistory = api.exportHistoryToCsv(null);
        System.out.println("Escaped line: " + escaped.get(1) + ", empty export: " + empty + ", null export: " + nullHistory);
        Assert.assertTrue(escaped.get(1).startsWith("1;\"Blue; big\";"));
        Assert.assertEquals(1, empty.size());
        Assert.assertTrue(nullHistory.isEmpty());
    }

    @Test
    public void testGetRoomStatistics() {
        Map<String, Long> stats = api.getRoomStatistics(bookings);
        System.out.println("Room statistics: " + stats);
        Assert.assertEquals(1, stats.size());
        Assert.assertEquals(Long.valueOf(2L), stats.get("Blue"));
        Assert.assertNull(stats.get("Green"));
    }

    @Test
    public void testGetRoomStatisticsEmpty() {
        Map<String, Long> stats = api.getRoomStatistics(new ArrayList<>());
        Map<String, Long> nullStats = api.getRoomStatistics(null);
        System.out.println("Empty statistics: " + stats + ", null statistics: " + nullStats);
        Assert.assertTrue(stats.isEmpty());
        Assert.assertTrue(nullStats.isEmpty());
    }

    @Test
    public void testGetDateStatistics() {
        Map<LocalDate, Long> stats = api.getDateStatistics(bookings);
        System.out.println("Date statistics: " + stats);
        Assert.assertEquals(2, stats.size());
        Assert.assertEquals(Long.valueOf(1L), stats.get(LocalDate.of(2026, 11, 20)));
        Assert.assertEquals(Long.valueOf(1L), stats.get(LocalDate.of(2026, 12, 3)));
        Assert.assertEquals(LocalDate.of(2026, 11, 20), stats.keySet().iterator().next());
    }

    @Test
    public void testGetPaymentStatistics() {
        Map<PaymentMethod, BigDecimal> stats = api.getPaymentStatistics(payments);
        System.out.println("Payment statistics: " + stats);
        Assert.assertEquals(new BigDecimal("2000.00"), stats.get(PaymentMethod.CARD));
        Assert.assertEquals(new BigDecimal("1000.00"), stats.get(PaymentMethod.SBP));
    }

    @Test
    public void testGetPaymentStatisticsIgnoresRefunded() {
        bobPayment.setStatus(PaymentStatus.REFUNDED);
        Map<PaymentMethod, BigDecimal> stats = api.getPaymentStatistics(payments);
        System.out.println("Payment statistics without refunded: " + stats);
        Assert.assertEquals(1, stats.size());
        Assert.assertNull(stats.get(PaymentMethod.SBP));
    }

    private String ids(List<Booking> list) {
        List<Long> ids = new ArrayList<>();
        for (Booking booking : list) {
            ids.add(booking.getId());
        }
        return ids.toString();
    }
}