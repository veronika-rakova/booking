package ru.sfedu.booking;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.notifications.NotificationType;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.UserStatus;
import ru.sfedu.booking.service.RoomService;

/**
 * Бизнес-операции на сохранённых данных: положительные и отрицательные случаи.
 */
public class StoredOperationsTest extends StorageTestBase {

    private static final LocalDateTime NOW = TestEntities.NOW;
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 2, 10, 0);

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private Booking book(Client client, Room room, LocalDateTime start) {
        return api.createBooking(client.getId(), room.getId(), start, start.plusHours(2), 3, NOW).orElseThrow();
    }

    private Booking book() {
        return book(entities.savedClient(), entities.savedOpenRoom(), START);
    }

    private Booking stored(Booking booking) {
        return api.bookings().findById(booking.getId()).orElseThrow();
    }

    @Test
    public void testRegisterClient() {
        Client client = entities.newClient();
        client.setEmail("  Anna@Example.com ");
        Assert.assertTrue(api.registerClient(client, NOW).isPresent());
        Client found = api.clients().findById(client.getId()).orElseThrow();
        Assert.assertEquals("anna@example.com", found.getEmail());
        Assert.assertEquals(UserStatus.ACTIVE, found.getStatus());
    }

    @Test
    public void testRegisterClientRefused() {
        Client client = api.registerClient(entities.newClient(), NOW).orElseThrow();
        Client sameEmail = entities.newClient();
        sameEmail.setEmail(client.getEmail().toUpperCase());
        Assert.assertFalse(api.registerClient(sameEmail, NOW).isPresent());
        Assert.assertFalse(api.registerClient(null, NOW).isPresent());
        Assert.assertEquals(1, api.clients().findAll().size());
    }

    @Test
    public void testRoomManagement() {
        Room room = entities.savedOpenRoom();
        room.setHourlyRate(new BigDecimal("1500"));
        Assert.assertTrue(api.updateRoom(room).isPresent());
        Room found = api.getRoomInfo(room.getId()).orElseThrow();
        Assert.assertEquals(new BigDecimal("1500.00"), found.getHourlyRate());
        Assert.assertEquals(7, found.getSlots().size());
        Assert.assertTrue(api.deleteRoom(room.getId()));
        Assert.assertFalse(api.getRoomInfo(room.getId()).isPresent());
    }

    @Test
    public void testRoomManagementRefused() {
        Room room = entities.savedOpenRoom();
        Room sameName = entities.newRoom();
        sameName.setName(" " + room.getName().toUpperCase() + " ");
        Assert.assertFalse(api.addRoom(sameName, NOW).isPresent());
        room.setCapacity(0);
        Assert.assertFalse(api.updateRoom(room).isPresent());
        Assert.assertFalse(api.deleteRoom(999L));
        Assert.assertEquals(1, api.rooms().findAll().size());
    }

    @Test
    public void testDeleteRoomWithBookingRefused() {
        Booking booking = book();
        Assert.assertFalse(api.deleteRoom(booking.getRoom().getId()));
        Assert.assertTrue(api.getRoomInfo(booking.getRoom().getId()).isPresent());
    }

    @Test
    public void testViewRooms() {
        Room cheap = entities.newRoom();
        cheap.setHourlyRate(new BigDecimal("100"));
        cheap.setCapacity(2);
        api.addRoom(cheap, NOW);
        Room big = entities.savedOpenRoom();
        Room closed = entities.newRoom();
        closed.setStatus(RoomStatus.MAINTENANCE);
        api.addRoom(closed, NOW);
        Assert.assertEquals(2, api.getAvailableRooms().size());
        Assert.assertEquals(2, api.filterRooms(RoomService.byMinCapacity(5)).size());
        Assert.assertEquals(cheap.getId(), api.sortRooms(RoomService.byHourlyRate()).get(0).getId());
        Assert.assertEquals(big.getName(), api.getRoomInfo(big.getId()).orElseThrow().getName());
        Assert.assertFalse(api.getRoomInfo(999L).isPresent());
    }

    @Test
    public void testCreateBooking() {
        Booking booking = book();
        Assert.assertEquals(new BigDecimal("2000.00"), stored(booking).getTotalPrice());
        Assert.assertEquals(BookingStatus.PENDING, stored(booking).getStatus());
    }

    @Test
    public void testCreateBookingRefused() {
        Client client = entities.savedClient();
        Room room = entities.savedOpenRoom();
        book(client, room, START);
        Long clientId = client.getId();
        Long roomId = room.getId();
        Assert.assertFalse("пересечение",
                api.createBooking(clientId, roomId, START.plusHours(1), START.plusHours(3), 3, NOW).isPresent());
        Assert.assertFalse("вместимость",
                api.createBooking(clientId, roomId, START.plusHours(3), START.plusHours(4), 11, NOW).isPresent());
        Assert.assertFalse("вне слота",
                api.createBooking(clientId, roomId, START.plusHours(7), START.plusHours(9), 3, NOW).isPresent());
        Assert.assertFalse("нет клиента",
                api.createBooking(999L, roomId, START.plusHours(3), START.plusHours(4), 3, NOW).isPresent());
        Assert.assertFalse("нет помещения",
                api.createBooking(clientId, 999L, START.plusHours(3), START.plusHours(4), 3, NOW).isPresent());
        Assert.assertEquals(1, api.bookings().findAll().size());
    }

    @Test
    public void testBookingRightAfterAnother() {
        Client client = entities.savedClient();
        Room room = entities.savedOpenRoom();
        book(client, room, START);
        Assert.assertTrue(api.createBooking(client.getId(), room.getId(),
                START.plusHours(2), START.plusHours(3), 3, NOW).isPresent());
    }

    @Test
    public void testRepeatBooking() {
        Booking booking = book();
        Booking repeated = api.repeatBooking(booking.getId(), START.plusDays(7), NOW).orElseThrow();
        Assert.assertNotEquals(booking.getId(), repeated.getId());
        Assert.assertEquals(START.plusDays(7).plusHours(2), stored(repeated).getEndTime());
        Assert.assertFalse(api.repeatBooking(booking.getId(), START, NOW).isPresent());
        Assert.assertFalse(api.repeatBooking(999L, START.plusDays(8), NOW).isPresent());
    }

    @Test
    public void testChangeAndExtendBooking() {
        Booking booking = book();
        Assert.assertTrue(api.changeBooking(booking.getId(), START.plusHours(1), START.plusHours(2), NOW).isPresent());
        Assert.assertEquals(new BigDecimal("1000.00"), stored(booking).getTotalPrice());
        Assert.assertTrue(api.extendBooking(booking.getId(), 1, NOW).isPresent());
        Assert.assertEquals(new BigDecimal("2000.00"), stored(booking).getTotalPrice());
        Assert.assertEquals(START.plusHours(3), stored(booking).getEndTime());
    }

    @Test
    public void testChangeAndExtendBookingRefused() {
        Booking booking = book();
        Assert.assertFalse(api.changeBooking(booking.getId(), START.plusHours(2), START, NOW).isPresent());
        Assert.assertFalse(api.extendBooking(booking.getId(), 10, NOW).isPresent());
        api.payBooking(booking.getId(), null, null, NOW).orElseThrow();
        Assert.assertFalse(api.extendBooking(booking.getId(), 1, NOW).isPresent());
        Assert.assertEquals(START.plusHours(2), stored(booking).getEndTime());
    }

    @Test
    public void testPayWithPromoCode() {
        Booking booking = book();
        api.createPromoCode("sale25", 25, NOW.toLocalDate(), NOW.toLocalDate().plusDays(5)).orElseThrow();
        Payment payment = api.payBooking(booking.getId(), null, "SALE25", NOW).orElseThrow();
        Payment found = api.payments().findById(payment.getId()).orElseThrow();
        Assert.assertEquals(new BigDecimal("1500.00"), found.getAmount());
        Assert.assertEquals(PaymentMethod.CARD, found.getMethod());
        Assert.assertEquals("SALE25", found.getPromoCode().getCode());
        Assert.assertEquals("INV-" + found.getId(), found.getInvoice().getNumber());
        Assert.assertEquals(BookingStatus.CONFIRMED, stored(booking).getStatus());
    }

    @Test
    public void testPayRefused() {
        Booking booking = book();
        Assert.assertFalse("нет промокода", api.payBooking(booking.getId(), null, "NOPE", NOW).isPresent());
        Assert.assertFalse("уже началось", api.payBooking(booking.getId(), null, null, START).isPresent());
        Assert.assertFalse("нет бронирования", api.payBooking(999L, null, null, NOW).isPresent());
        Assert.assertEquals(BookingStatus.PENDING, stored(booking).getStatus());
        Assert.assertTrue(api.payments().findAll().isEmpty());
        Assert.assertTrue(hasNotification(booking, NotificationType.PAYMENT_FAILED));
        api.payBooking(booking.getId(), null, null, NOW).orElseThrow();
        int notifications = api.notifications().findAll().size();
        Assert.assertFalse("уже оплачено", api.payBooking(booking.getId(), null, null, NOW).isPresent());
        Assert.assertEquals("лишних уведомлений нет", notifications, api.notifications().findAll().size());
        Assert.assertEquals(1, api.payments().findAll().size());
    }

    @Test
    public void testCancelAndRefund() {
        Booking booking = book();
        api.payBooking(booking.getId(), PaymentMethod.SBP, null, NOW).orElseThrow();
        Assert.assertFalse("сначала отмена", api.refundPayment(booking.getId(), "Не нужно", NOW).isPresent());
        Assert.assertTrue(api.cancelBooking(booking.getId(), "Не нужно", NOW).isPresent());
        Assert.assertTrue(api.refundPayment(booking.getId(), "Не нужно", NOW).isPresent());
        Assert.assertFalse("второй возврат", api.refundPayment(booking.getId(), "Не нужно", NOW).isPresent());
        Assert.assertFalse("вторая отмена", api.cancelBooking(booking.getId(), "Не нужно", NOW).isPresent());
        Assert.assertEquals(new BigDecimal("2000.00"), stored(booking).getPayment().getRefund().getAmount());
        Assert.assertTrue(api.getPaymentStatistics().isEmpty());
    }

    @Test
    public void testPromoCodes() {
        PromoCode created = api.createPromoCode("new10", 10, NOW.toLocalDate(), NOW.toLocalDate()).orElseThrow();
        Assert.assertEquals("NEW10", created.getCode());
        Assert.assertFalse(api.createPromoCode("NEW10", 20, NOW.toLocalDate(), NOW.toLocalDate()).isPresent());
        Assert.assertFalse(api.createPromoCode("ZERO", 0, NOW.toLocalDate(), NOW.toLocalDate()).isPresent());
        Assert.assertTrue(api.deactivatePromoCode("new10").isPresent());
        Assert.assertFalse(api.promoCodes().findById(created.getId()).orElseThrow().isActive());
        Assert.assertFalse(api.deactivatePromoCode("NOPE").isPresent());
    }

    @Test
    public void testHistoryFiltersAndExport() throws Exception {
        Client client = entities.savedClient();
        Room room = entities.savedOpenRoom();
        Booking first = book(client, room, START);
        Booking second = book(client, room, START.plusDays(3));
        api.cancelBooking(first.getId(), "Перенос", NOW);
        List<Booking> history = api.getBookingHistory(client.getId());
        Assert.assertEquals(second.getId(), history.get(0).getId());
        Assert.assertEquals(1, api.filterHistoryByStatus(client.getId(), BookingStatus.CANCELLED).size());
        Assert.assertEquals(1, api.filterHistoryByDates(client.getId(), START.toLocalDate(), START.toLocalDate()).size());
        Assert.assertTrue(api.getBookingDetails(first.getId()).orElseThrow().contains("CANCELLED"));
        File file = new File(folder.getRoot(), "export/history.csv");
        Assert.assertTrue(api.exportHistoryToFile(client.getId(), file.getPath()));
        Assert.assertEquals(3, Files.readAllLines(file.toPath()).size());
    }

    @Test
    public void testHistoryRefused() {
        Assert.assertTrue(api.getBookingHistory(999L).isEmpty());
        Assert.assertFalse(api.getBookingDetails(999L).isPresent());
        Assert.assertFalse(api.exportHistoryToFile(999L, "history.csv"));
        Client client = entities.savedClient();
        Assert.assertFalse(api.exportHistoryToFile(client.getId(), " "));
        Assert.assertFalse("путь — это папка", api.exportHistoryToFile(client.getId(), folder.getRoot().getPath()));
    }

    @Test
    public void testReviewAfterFinishedBooking() {
        Booking booking = book();
        Assert.assertFalse("ещё не оплачено",
                api.leaveReview(booking.getId(), 5, "Рано", START.plusHours(3)).isPresent());
        api.payBooking(booking.getId(), null, null, NOW).orElseThrow();
        Assert.assertFalse("ещё не прошло", api.leaveReview(booking.getId(), 5, "Рано", NOW).isPresent());
        Assert.assertTrue(api.leaveReview(booking.getId(), 4, "Хорошо", START.plusHours(3)).isPresent());
        Assert.assertFalse("второй отзыв",
                api.leaveReview(booking.getId(), 5, "Ещё", START.plusHours(3)).isPresent());
        Assert.assertEquals(BookingStatus.COMPLETED, stored(booking).getStatus());
        Assert.assertEquals(1, api.getRoomReviews(booking.getRoom().getId()).size());
        Assert.assertEquals(Optional.of(new BigDecimal("4.00")), api.getAverageRating(booking.getRoom().getId()));
        Assert.assertFalse(api.getAverageRating(999L).isPresent());
    }

    @Test
    public void testCompleteFinishedBookings() {
        Booking paid = book();
        Booking unpaid = book();
        api.payBooking(paid.getId(), null, null, NOW).orElseThrow();
        Assert.assertTrue(api.completeFinishedBookings(NOW).isEmpty());
        Assert.assertEquals(1, api.completeFinishedBookings(START.plusHours(2)).size());
        Assert.assertEquals(BookingStatus.COMPLETED, stored(paid).getStatus());
        Assert.assertEquals(BookingStatus.PENDING, stored(unpaid).getStatus());
    }

    @Test
    public void testNotifications() {
        Booking booking = book();
        api.payBooking(booking.getId(), null, null, NOW).orElseThrow();
        Assert.assertTrue(hasNotification(booking, NotificationType.PAYMENT_RECEIVED));
        Assert.assertTrue(hasNotification(booking, NotificationType.BOOKING_CONFIRMED));
        Assert.assertTrue("слишком рано", api.sendReminders(NOW.minusDays(1)).isEmpty());
        Assert.assertEquals(1, api.sendReminders(START.minusHours(5)).size());
        Assert.assertTrue("повторно не отправляем", api.sendReminders(START.minusHours(4)).isEmpty());
        Assert.assertTrue(api.sendReminders(null).isEmpty());
        api.cancelBooking(booking.getId(), "Перенос", NOW);
        Assert.assertTrue(hasNotification(booking, NotificationType.BOOKING_CANCELLED));
    }

    private boolean hasNotification(Booking booking, NotificationType type) {
        for (Notification notification : api.getNotifications(booking.getClient().getId())) {
            if (notification.getType() == type) {
                return true;
            }
        }
        return false;
    }
}