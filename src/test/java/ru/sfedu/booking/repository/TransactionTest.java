package ru.sfedu.booking.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import ru.sfedu.booking.BookingClient;
import ru.sfedu.booking.TestEntities;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Client;

@RunWith(Parameterized.class)
public class TransactionTest {

    private static final LocalDateTime NOW = TestEntities.NOW;
    private static final LocalDateTime START = NOW.plusDays(1).withHour(10);
    private static final int SLOTS = 7;

    @Parameterized.Parameter
    public StorageType type;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private TestStorage testStorage;
    private DataStorage storage;
    private BreakableHistory history;
    private BookingClient api;
    private TestEntities entities;

    @Parameterized.Parameters(name = "{0}")
    public static List<StorageType> types() {
        return Arrays.asList(StorageType.values());
    }

    @Before
    public void setUp() {
        testStorage = new TestStorage(type, folder.getRoot().toPath());
        storage = testStorage.get();
        history = testStorage.breakableHistory();
        api = new BookingClient(storage);
        entities = new TestEntities(api);
    }

    @After
    public void tearDown() {
        if (testStorage != null) {
            testStorage.close();
        }
    }

    private long count(Class<?> entityType) {
        return storage.repository(entityType).count();
    }

    private Booking savedPendingBooking() {
        return api.createBooking(entities.savedClient().getId(), entities.savedOpenRoom().getId(), START,
                START.plusHours(1), 2, NOW).orElseThrow();
    }

    @Test
    public void testCascadeDelete() {
        Room room = entities.savedOpenRoom();
        Assert.assertEquals(SLOTS, count(AvailabilitySlot.class));
        Assert.assertTrue(api.deleteRoom(room.getId()));
        Assert.assertEquals(0, count(Room.class));
        Assert.assertEquals(0, count(AvailabilitySlot.class));
    }

    @Test
    public void testCascadeDeleteIsUndoneWhenHistoryFails() {
        Room room = entities.savedOpenRoom();
        history.setBroken(true);
        Assert.assertThrows(DataSourceException.class, () -> api.deleteRoom(room.getId()));
        Assert.assertThrows(DataSourceException.class, () -> api.rooms().delete(room.getId()));
        history.setBroken(false);
        Room found = api.getRoomInfo(room.getId()).orElseThrow();
        Assert.assertEquals(EntityCatalog.ROOM.toMap(room), EntityCatalog.ROOM.toMap(found));
        Assert.assertEquals(SLOTS, found.getSlots().size());
        Assert.assertTrue(api.deleteRoom(room.getId()));
    }

    @Test
    public void testClientWithNotificationsIsNotDeletedPartly() {
        Client client = entities.savedClient();
        api.notifications().create(entities.newNotification(client)).orElseThrow();
        history.setBroken(true);
        Assert.assertThrows(DataSourceException.class, () -> api.clients().delete(client.getId()));
        Assert.assertEquals(1, count(Client.class));
        Assert.assertEquals(1, count(Notification.class));
        history.setBroken(false);
        Assert.assertTrue(api.clients().delete(client.getId()));
        Assert.assertEquals(0, count(Notification.class));
    }

    @Test
    public void testNothingIsSavedWithoutHistory() {
        Booking booking = savedPendingBooking();
        long notifications = count(Notification.class);
        history.setBroken(true);
        Assert.assertThrows(DataSourceException.class, () -> entities.savedRoom());
        Assert.assertThrows(DataSourceException.class,
                () -> api.payBooking(booking.getId(), PaymentMethod.CARD, null, NOW));
        Assert.assertEquals(1, count(Room.class));
        Assert.assertEquals(0, count(Payment.class));
        Assert.assertEquals(0, count(Invoice.class));
        Assert.assertEquals(notifications, count(Notification.class));
        Assert.assertEquals(BookingStatus.PENDING,
                api.bookings().findById(booking.getId()).orElseThrow().getStatus());
    }

    @Test
    public void testRefusedReviewDoesNotChangeBooking() {
        Booking booking = savedPendingBooking();
        api.payBooking(booking.getId(), PaymentMethod.CARD, null, NOW).orElseThrow();
        Assert.assertFalse(api.leaveReview(booking.getId(), 9, "Много звёзд", START.plusHours(3)).isPresent());
        Assert.assertEquals(BookingStatus.CONFIRMED,
                api.bookings().findById(booking.getId()).orElseThrow().getStatus());
        Assert.assertTrue(api.leaveReview(booking.getId(), 5, "Отлично", START.plusHours(3)).isPresent());
        Assert.assertEquals(BookingStatus.COMPLETED,
                api.bookings().findById(booking.getId()).orElseThrow().getStatus());
    }

    @Test
    public void testUpdateIsUndone() {
        Room room = entities.savedRoom();
        String name = room.getName();
        room.setName("Новое имя");
        history.setBroken(true);
        Assert.assertThrows(DataSourceException.class, () -> api.rooms().update(room));
        Assert.assertEquals(name, api.rooms().findById(room.getId()).orElseThrow().getName());
    }

    @Test
    public void testFailureInTheMiddle() {
        Room room = entities.savedOpenRoom();
        EntityRepository<AvailabilitySlot, Long> slots = storage.repository(AvailabilitySlot.class);
        Assert.assertThrows(DataSourceException.class, () -> storage.inTransaction(() -> {
            slots.deleteById(room.getSlots().get(0).getId());
            slots.deleteById(room.getSlots().get(1).getId());
            Assert.assertEquals(SLOTS - 2, slots.count());
            throw new DataSourceException("failure");
        }));
        Assert.assertEquals(SLOTS, slots.count());
    }

    @Test
    public void testInnerTransactionIsPartOfOuter() {
        Assert.assertThrows(DataSourceException.class, () -> storage.inTransaction(() -> {
            entities.savedRoom();
            throw new DataSourceException("failure");
        }));
        Assert.assertEquals(0, count(Room.class));
        Assert.assertEquals(0, history.count());
        Assert.assertEquals("done", storage.inTransaction(() -> "done"));
    }

    @Test
    public void testRefusalIsWrittenAsFault() {
        Assert.assertFalse(api.deleteRoom(999L));
        List<HistoryContent> records = history.findAll();
        Assert.assertEquals(1, records.size());
        Assert.assertEquals(HistoryStatus.FAULT, records.get(0).getStatus());
    }

    @Test
    public void testParallelBookingOfSameTime() throws Exception {
        Long clientId = entities.savedClient().getId();
        Long roomId = entities.savedOpenRoom().getId();
        Callable<Boolean> request = () -> api.createBooking(clientId, roomId, START, START.plusHours(1), 2, NOW)
                .isPresent();
        ExecutorService threads = Executors.newFixedThreadPool(4);
        int created = 0;
        try {
            for (Future<Boolean> answer : new ArrayList<>(threads.invokeAll(List.of(request, request, request, request)))) {
                created += answer.get() ? 1 : 0;
            }
        } finally {
            threads.shutdown();
        }
        Assert.assertEquals(1, created);
        Assert.assertEquals(1, count(Booking.class));
    }
}