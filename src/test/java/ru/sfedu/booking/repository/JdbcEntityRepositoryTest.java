package ru.sfedu.booking.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import ru.sfedu.booking.BookingClient;
import ru.sfedu.booking.Constants;
import ru.sfedu.booking.TestEntities;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.User;

public class JdbcEntityRepositoryTest {

    private JdbcConnection connection;
    private DataStorage storage;
    private TestEntities entities;

    @Before
    public void setUp() {
        connection = TestJdbc.connectOrSkip(StorageType.HSQL);
        storage = DataStorage.jdbc(connection);
        entities = new TestEntities(new BookingClient(storage));
    }

    @After
    public void tearDown() {
        connection.close();
    }

    @Test
    public void testNames() {
        Assert.assertEquals("hourly_rate", JdbcEntityRepository.toColumn("hourlyRate"));
        Assert.assertEquals("hourlyRate", JdbcEntityRepository.toField("HOURLY_RATE"));
        Assert.assertEquals("id", JdbcEntityRepository.toField("ID"));
    }

    @Test
    public void testRowIsWrittenToTable() throws SQLException {
        Room room = entities.savedRoom();
        try (Statement statement = connection.getConnection().createStatement();
             ResultSet rows = statement.executeQuery("SELECT name, capacity, has_projector FROM rooms")) {
            Assert.assertTrue(rows.next());
            Assert.assertEquals(room.getName(), rows.getString("name"));
            Assert.assertEquals(10, rows.getInt("capacity"));
            Assert.assertTrue(rows.getBoolean("has_projector"));
            Assert.assertFalse(rows.next());
        }
    }

    @Test
    public void testClientsAndAdminsShareTable() {
        EntityRepository<Client, Long> clients = storage.repository(Client.class);
        EntityRepository<Admin, Long> admins = storage.repository(Admin.class);
        Client client = entities.savedClient();
        Admin admin = entities.newAdmin();
        Assert.assertTrue(admins.create(admin));
        Assert.assertEquals(1, clients.count());
        Assert.assertEquals(1, admins.count());
        Assert.assertEquals(2, storage.repository(User.class).count());
        Assert.assertFalse(clients.findById(admin.getId()).isPresent());
        Assert.assertFalse(clients.deleteById(admin.getId()));
        Admin sameId = entities.newAdmin();
        sameId.setId(client.getId());
        Assert.assertFalse(admins.create(sameId));
        Assert.assertFalse(admins.update(sameId));
    }

    @Test
    public void testFindByField() {
        EntityRepository<Room, Long> rooms = storage.repository(Room.class);
        Room room = entities.savedRoom();
        Assert.assertEquals(1, rooms.findByField(Constants.FIELD_NAME, room.getName()).size());
        Assert.assertTrue(rooms.findByField(Constants.FIELD_NAME, "' OR '1' = '1").isEmpty());
        Assert.assertTrue(rooms.findByField("name = name OR name", room.getName()).isEmpty());
        Assert.assertTrue(rooms.findByField(Constants.FIELD_NAME, null).isEmpty());
    }

    @Test
    public void testHistoryKeepsObject() {
        HistoryContent content = TestHistory.newContent("addRoom");
        Assert.assertTrue(storage.history().create(content));
        Assert.assertFalse(storage.history().create(content));
        HistoryContent found = storage.history().findById(content.getId()).orElseThrow();
        Assert.assertEquals(content.getObject(), found.getObject());
        Assert.assertEquals(content.getCreatedDate(), found.getCreatedDate());
        content.setId(null);
        Assert.assertTrue(storage.history().create(content));
        Assert.assertNotNull(content.getId());
    }

    @Test
    public void testNullArguments() {
        EntityRepository<Room, Long> rooms = storage.repository(Room.class);
        Assert.assertFalse(rooms.create(null));
        Assert.assertFalse(rooms.findById(null).isPresent());
        Assert.assertFalse(rooms.update(null));
        Assert.assertFalse(rooms.update(entities.newRoom()));
        Assert.assertFalse(rooms.deleteById(null));
    }

    @Test(expected = DataSourceException.class)
    public void testForeignKey() {
        Room missing = entities.newRoom();
        missing.setId(999L);
        storage.repository(ru.sfedu.booking.model.rooms.AvailabilitySlot.class)
                .create(entities.newSlot(missing, java.time.DayOfWeek.MONDAY));
    }

    @Test
    public void testClosedConnection() {
        EntityRepository<Room, Long> rooms = storage.repository(Room.class);
        connection.close();
        Assert.assertThrows(DataSourceException.class, rooms::findAll);
        Assert.assertThrows(DataSourceException.class, rooms::count);
        Assert.assertThrows(DataSourceException.class, () -> rooms.create(entities.newRoom()));
        Assert.assertThrows(DataSourceException.class, () -> rooms.deleteById(1L));
        List<Room> viaApi = new BookingClient(storage).rooms().findAll();
        Assert.assertTrue(viaApi.isEmpty());
    }
}