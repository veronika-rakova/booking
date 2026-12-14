package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Client;

/**
 * Весь путь клиента: регистрация → помещение → бронирование → оплата → отмена → возврат → отзыв → история → статистика.
 * Бронирований два, потому что отзыв можно оставить только о состоявшемся, а возврат — только за отменённое.
 */
public class FullScenarioTest extends StorageTestBase {

    private static final LocalDateTime NOW = TestEntities.NOW;
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 2, 10, 0);

    @Test
    public void testFullScenario() {
        Client client = api.registerClient(entities.newClient(), NOW).orElseThrow();
        Room room = entities.savedOpenRoom();
        api.createPromoCode("START10", 10, NOW.toLocalDate(), NOW.toLocalDate().plusDays(10)).orElseThrow();

        Booking visited = api.createBooking(client.getId(), room.getId(), START, START.plusHours(2), 4, NOW).orElseThrow();
        Booking cancelled = api.repeatBooking(visited.getId(), START.plusDays(1), NOW).orElseThrow();
        Assert.assertEquals(new BigDecimal("1800.00"),
                api.payBooking(visited.getId(), PaymentMethod.SBP, "START10", NOW).orElseThrow().getAmount());
        Assert.assertTrue(api.payBooking(cancelled.getId(), null, null, NOW).isPresent());

        Assert.assertTrue(api.cancelBooking(cancelled.getId(), "Заболел докладчик", NOW.plusHours(1)).isPresent());
        Refund refund = api.refundPayment(cancelled.getId(), "Заболел докладчик", NOW.plusHours(1)).orElseThrow();
        Assert.assertEquals(new BigDecimal("2000.00"), refund.getAmount());

        Assert.assertTrue(api.leaveReview(visited.getId(), 5, "Светло и тихо", START.plusHours(3)).isPresent());
        Assert.assertEquals(new BigDecimal("5.00"), api.getAverageRating(room.getId()).orElseThrow());

        List<Booking> history = api.getBookingHistory(client.getId());
        Assert.assertEquals(2, history.size());
        Assert.assertEquals(BookingStatus.CANCELLED, history.get(0).getStatus());
        Assert.assertEquals(BookingStatus.COMPLETED, history.get(1).getStatus());

        Assert.assertEquals(Map.of(room.getName(), 1L), api.getRoomStatistics());
        Assert.assertEquals(Map.of(START.toLocalDate(), 1L), api.getDateStatistics());
        Assert.assertEquals(Map.of(PaymentMethod.SBP, new BigDecimal("1800.00")), api.getPaymentStatistics());

        Assert.assertFalse("вторая отмена запрещена", api.cancelBooking(cancelled.getId(), "Ещё раз", NOW).isPresent());
        Assert.assertEquals(1, recorded("leaveReview", HistoryStatus.SUCCESS));
        Assert.assertEquals(1, recorded("cancelBooking", HistoryStatus.SUCCESS));
        Assert.assertEquals(1, recorded("cancelBooking", HistoryStatus.FAULT));
    }

    private int recorded(String methodName, HistoryStatus status) {
        int result = 0;
        for (HistoryContent content : api.history().findAll()) {
            if (content.getMethodName().equals(methodName) && content.getStatus() == status) {
                result++;
            }
        }
        return result;
    }
}