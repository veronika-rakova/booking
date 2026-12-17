package ru.sfedu.booking.repository;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import ru.sfedu.booking.BookingClient;
import ru.sfedu.booking.Constants;
import ru.sfedu.booking.TestConfig;
import ru.sfedu.booking.TestEntities;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;

@RunWith(Parameterized.class)
public class JdbcTransactionTest {

    private static final String BLOCKER = "delete_blocker";

    @Parameterized.Parameter
    public StorageType type;

    private JdbcConnection jdbc;
    private DataStorage storage;
    private BookingClient api;
    private TestEntities entities;

    @Parameterized.Parameters(name = "{0}")
    public static List<StorageType> types() {
        return Arrays.asList(StorageType.HSQL, StorageType.MYSQL);
    }

    @Before
    public void setUp() {
        jdbc = TestJdbc.connectOrSkip(type);
        storage = DataStorage.jdbc(jdbc);
        api = new BookingClient(storage);
        entities = new TestEntities(api);
    }

    @After
    public void tearDown() {
        if (jdbc != null) {
            jdbc.close();
        }
    }

    private void sql(String text) {
        try (Statement statement = jdbc.getConnection().createStatement()) {
            statement.execute(text);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    public void testParentIsBlockedAndChildrenStay() {
        Room room = entities.savedOpenRoom();
        sql("CREATE TABLE " + BLOCKER + " (room_id BIGINT, FOREIGN KEY (room_id) REFERENCES rooms (id))");
        sql("INSERT INTO " + BLOCKER + " VALUES (" + room.getId() + ")");
        try {
            Assert.assertThrows(DataSourceException.class, () -> api.deleteRoom(room.getId()));
            Assert.assertEquals(7, api.getRoomInfo(room.getId()).orElseThrow().getSlots().size());
            HistoryContent last = api.history().findByField(Constants.HISTORY_FIELD_METHOD_NAME, "deleteRoom").get(0);
            Assert.assertEquals(HistoryStatus.FAULT, last.getStatus());
        } finally {
            sql("DROP TABLE " + BLOCKER);
        }
        Assert.assertTrue(api.deleteRoom(room.getId()));
        Assert.assertEquals(0, storage.repository(AvailabilitySlot.class).count());
    }

    @Test
    public void testAutoCommitIsRestored() throws SQLException {
        Connection connection = jdbc.getConnection();
        jdbc.inTransaction(() -> jdbc.inTransaction(() -> true));
        Assert.assertTrue(connection.getAutoCommit());
        Assert.assertThrows(IllegalStateException.class, () -> jdbc.inTransaction(() -> {
            throw new IllegalStateException("failure");
        }));
        Assert.assertTrue(connection.getAutoCommit());
    }

    @Test
    public void testTwoProgramsBookSameTime() throws Exception {
        Long clientId = entities.savedClient().getId();
        Long roomId = entities.savedOpenRoom().getId();
        LocalDateTime start = TestEntities.NOW.plusDays(1).withHour(10);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        int created = 0;
        try (JdbcConnection second = new JdbcConnection(new TestConfig(), type)) {
            List<Callable<Boolean>> requests = new ArrayList<>();
            for (BookingClient client : List.of(api, new BookingClient(DataStorage.jdbc(second)))) {
                requests.add(() -> client.createBooking(clientId, roomId, start, start.plusHours(1), 2,
                        TestEntities.NOW).isPresent());
            }
            for (Future<Boolean> answer : threads.invokeAll(requests)) {
                created += isCreated(answer) ? 1 : 0;
            }
        } finally {
            threads.shutdown();
        }
        Assert.assertEquals(1, created);
        Assert.assertEquals(1, storage.repository(Booking.class).count());
    }

    private boolean isCreated(Future<Boolean> answer) throws InterruptedException {
        try {
            return answer.get();
        } catch (ExecutionException e) {
            Assert.assertTrue(String.valueOf(e.getCause()), e.getCause() instanceof DataSourceException);
            return false;
        }
    }

    @Test
    public void testExternalHistoryIsUndoneWhenCommitFails() {
        EntityRepository<HistoryContent, UUID> external =
                new RecordRepository<>(new RecordStore(), EntityCatalog.HISTORY, storage.journal());
        storage.keepHistoryIn(external);
        Assert.assertThrows(DataSourceException.class, () -> storage.inTransaction(() -> {
            external.create(TestHistory.newContent("addRoom"));
            Assert.assertEquals(1, external.count());
            jdbc.close();
            return true;
        }));
        Assert.assertEquals(0, external.count());
        Assert.assertThrows(DataSourceException.class, () -> jdbc.inTransaction(() -> true));
    }
}