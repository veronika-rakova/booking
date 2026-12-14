package ru.sfedu.booking;

import java.util.List;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.repository.MongoConnection;
import ru.sfedu.booking.repository.TestMongo;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

/**
 * Подключение BookingClient к MongoDB: работа с базой, запись истории, недоступный сервер, закрытие.
 */
public class BookingClientConnectionTest {

    /** Настройки, в которых порт указывает туда, где MongoDB точно нет. */
    private static class WrongPortConfig extends PropertiesConfigurationUtil {
        @Override
        public Optional<Integer> getInt(String key) {
            if (Constants.MONGO_PORT.equals(key)) {
                return Optional.of(1);
            }
            return Constants.MONGO_TIMEOUT_MS.equals(key) ? Optional.of(200) : super.getInt(key);
        }
    }

    private void clearTestDatabase() {
        MongoConnection connection = TestMongo.connectOrSkip();
        connection.getDatabase().drop();
        TestMongo.close(connection);
    }

    private void assertWorksWithoutMongo(BookingClient api) {
        Assert.assertFalse(api.isMongoAvailable());
        Room room = new TestEntities(api).newRoom();
        Assert.assertTrue(api.addRoom(room, TestEntities.NOW).isPresent());
        Assert.assertTrue(api.getRoomInfo(room.getId()).isPresent());
    }

    @Test
    public void testOperationIsWrittenToHistoryAndRead() {
        clearTestDatabase();
        try (BookingClient api = StorageTestBase.newMongoClient()) {
            Assert.assertTrue(api.isMongoAvailable());
            Client client = new TestEntities(api).newClient();
            api.registerClient(client, TestEntities.NOW).orElseThrow();
            api.registerClient(null, TestEntities.NOW);

            List<HistoryContent> history = api.history().findAll();
            Assert.assertEquals(2, history.size());
            HistoryContent success = history.get(0);
            Assert.assertEquals("Client", success.getClassName());
            Assert.assertEquals("registerClient", success.getMethodName());
            Assert.assertEquals(HistoryStatus.SUCCESS, success.getStatus());
            Assert.assertEquals(Constants.DEFAULT_ACTOR, success.getActor());
            Assert.assertEquals(client.getEmail(), success.getObject().get("email"));
            Assert.assertFalse("пароль в историю не пишем", success.getObject().containsKey("passwordHash"));
            Assert.assertEquals(HistoryStatus.FAULT, history.get(1).getStatus());
        }
    }

    @Test
    public void testDataSurvivesRestart() {
        clearTestDatabase();
        Long roomId;
        try (BookingClient first = StorageTestBase.newMongoClient()) {
            roomId = new TestEntities(first).savedOpenRoom().getId();
        }
        try (BookingClient second = StorageTestBase.newMongoClient()) {
            Assert.assertEquals(7, second.getRoomInfo(roomId).orElseThrow().getSlots().size());
        }
    }

    @Test
    public void testOperationsAfterClose() {
        clearTestDatabase();
        BookingClient api = StorageTestBase.newMongoClient();
        api.close();
        Assert.assertFalse(api.isMongoAvailable());
        Assert.assertFalse(api.addRoom(new TestEntities(api).newRoom(), TestEntities.NOW).isPresent());
        Assert.assertTrue(api.getAvailableRooms().isEmpty());
        Assert.assertTrue(api.rooms().findAll().isEmpty());
        Assert.assertFalse(api.rooms().delete(1L));
    }

    @Test
    public void testMongoIsNotAvailable() {
        try (BookingClient api = new BookingClient(new WrongPortConfig(), Constants.MONGO_TEST_DATABASE,
                Constants.MONGO_TEST_COLLECTION)) {
            assertWorksWithoutMongo(api);
            Assert.assertEquals(1, api.history().findAll().size());
        }
    }

    @Test
    public void testWrongConfigurationKey() {
        try (BookingClient api = new BookingClient(new PropertiesConfigurationUtil(), "mongo.no.such.key",
                Constants.MONGO_TEST_COLLECTION)) {
            assertWorksWithoutMongo(api);
        }
    }
}