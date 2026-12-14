package ru.sfedu.booking;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.repository.MongoConnection;
import ru.sfedu.booking.repository.StorageType;
import ru.sfedu.booking.repository.TestJdbc;
import ru.sfedu.booking.repository.TestMongo;
import ru.sfedu.booking.utils.ConfigurationUtil;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;
import ru.sfedu.booking.utils.XmlConfigurationUtil;
import ru.sfedu.booking.utils.YamlConfigurationUtil;

public class StorageSwitchTest {

    private static final String HSQL_URL = StorageType.HSQL.key(Constants.JDBC_URL);
    private static final String MYSQL_URL = StorageType.MYSQL.key(Constants.JDBC_URL);

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private TestConfig config(StorageType type) {
        String root = folder.getRoot().getPath().replace('\\', '/');
        return new TestConfig()
                .with(Constants.STORAGE_TYPE, type.name().toLowerCase())
                .with(Constants.STORAGE_FILES_PATH, root)
                .with(HSQL_URL, "jdbc:hsqldb:file:" + root + "/hsql/booking;sql.syntax_mys=true;shutdown=true");
    }

    @Test
    public void testSwitchByConfig() {
        for (StorageType type : List.of(StorageType.HSQL, StorageType.CSV, StorageType.XML)) {
            ConfigurationUtil config = config(type).withoutMongo();
            Long roomId;
            try (BookingClient api = new BookingClient(config)) {
                Assert.assertEquals(type, api.getStorageType());
                roomId = new TestEntities(api).savedOpenRoom().getId();
            }
            try (BookingClient api = new BookingClient(config)) {
                Assert.assertEquals(7, api.getRoomInfo(roomId).orElseThrow().getSlots().size());
                Assert.assertEquals("addRoom", api.history().findAll().get(0).getMethodName());
            }
        }
    }

    @Test
    public void testSwitchToMysql() {
        TestJdbc.connectOrSkip(StorageType.MYSQL).close();
        try (BookingClient api = new BookingClient(config(StorageType.MYSQL).withoutMongo())) {
            Assert.assertEquals(StorageType.MYSQL, api.getStorageType());
            Assert.assertNotNull(new TestEntities(api).savedOpenRoom().getId());
        }
    }

    @Test
    public void testMemoryByConfig() {
        ConfigurationUtil config = config(StorageType.MEMORY).withoutMongo();
        try (BookingClient api = new BookingClient(config)) {
            Assert.assertEquals(StorageType.MEMORY, api.getStorageType());
            new TestEntities(api).savedRoom();
        }
        try (BookingClient api = new BookingClient(config)) {
            Assert.assertTrue(api.rooms().findAll().isEmpty());
        }
    }

    @Test
    public void testHistoryStaysInMongo() {
        MongoConnection connection = TestMongo.connectOrSkip();
        connection.getDatabase().drop();
        TestMongo.close(connection);
        try (BookingClient api = new BookingClient(config(StorageType.HSQL))) {
            Assert.assertTrue(api.isMongoAvailable());
            Assert.assertEquals(StorageType.HSQL, api.getStorageType());
            new TestEntities(api).savedOpenRoom();
        }
        try (BookingClient mongo = new BookingClient(config(StorageType.MONGO))) {
            Assert.assertEquals(StorageType.MONGO, mongo.getStorageType());
            Assert.assertEquals("addRoom", mongo.history().findAll().get(0).getMethodName());
            Assert.assertTrue(mongo.rooms().findAll().isEmpty());
        }
    }

    @Test
    public void testUnavailableStorageFallsBackToMemory() {
        List<TestConfig> configs = Arrays.asList(
                config(StorageType.MONGO),
                config(StorageType.HSQL).with(HSQL_URL, "jdbc:nosuchdatabase:test"),
                config(StorageType.MYSQL).with(MYSQL_URL, "jdbc:mysql://localhost:1/booking?connectTimeout=200"),
                config(StorageType.CSV).with(Constants.STORAGE_FILES_PATH, null),
                config(StorageType.XML).with(Constants.STORAGE_FILES_PATH, "wrong\0path"));
        for (TestConfig config : configs) {
            try (BookingClient api = new BookingClient(config.withoutMongo())) {
                Assert.assertEquals(StorageType.MEMORY, api.getStorageType());
                Assert.assertFalse(api.isMongoAvailable());
                Room room = new TestEntities(api).savedOpenRoom();
                Assert.assertTrue(api.getRoomInfo(room.getId()).isPresent());
            }
        }
    }

    @Test
    public void testAllConfigFormatsHaveSameSettings() {
        ConfigurationUtil properties = new PropertiesConfigurationUtil();
        Assert.assertTrue(properties.getString(Constants.STORAGE_TYPE).isPresent());
        for (ConfigurationUtil other : List.of(new YamlConfigurationUtil(), new XmlConfigurationUtil())) {
            Assert.assertTrue(other.getString(Constants.STORAGE_TYPE).isPresent());
            for (String key : List.of(Constants.STORAGE_FILES_PATH, Constants.DATA_CSV_PATH, Constants.DATA_XML_PATH,
                    HSQL_URL, MYSQL_URL, StorageType.MYSQL.key(Constants.JDBC_USER),
                    StorageType.MYSQL.key(Constants.JDBC_PASSWORD), StorageType.HSQL.key(Constants.JDBC_USER))) {
                Assert.assertTrue(key, properties.getString(key).isPresent());
                Assert.assertEquals(key, properties.getString(key), other.getString(key));
            }
        }
    }
}