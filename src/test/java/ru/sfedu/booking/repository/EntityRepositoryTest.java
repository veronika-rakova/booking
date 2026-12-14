package ru.sfedu.booking.repository;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import ru.sfedu.booking.BookingClient;
import ru.sfedu.booking.Constants;
import ru.sfedu.booking.TestEntities;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.rooms.Room;

@RunWith(Parameterized.class)
public class EntityRepositoryTest {

    private static final long MISSING_ID = 999L;

    @Parameterized.Parameter
    public StorageType type;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private MongoConnection mongo;
    private JdbcConnection jdbc;
    private EntityRepository<Room, Long> rooms;
    private EntityRepository<HistoryContent, UUID> history;
    private TestEntities entities;

    @Parameterized.Parameters(name = "{0}")
    public static List<StorageType> types() {
        return Arrays.asList(StorageType.values());
    }

    @Before
    public void setUp() {
        DataStorage storage = openCleanStorage();
        rooms = storage.repository(Room.class);
        history = storage.history();
        entities = new TestEntities(new BookingClient(storage));
    }

    private DataStorage openCleanStorage() {
        return switch (type) {
            case MEMORY -> DataStorage.inMemory();
            case CSV -> DataStorage.csv(folder.getRoot().toPath());
            case XML -> DataStorage.xml(folder.getRoot().toPath());
            case HSQL, MYSQL -> {
                jdbc = TestJdbc.connectOrSkip(type);
                yield DataStorage.jdbc(jdbc);
            }
            case MONGO -> {
                mongo = TestMongo.connectOrSkip();
                mongo.getDatabase().drop();
                yield DataStorage.mongo(mongo.getDatabase(), Constants.COLLECTION_HISTORY);
            }
        };
    }

    @After
    public void tearDown() {
        if (jdbc != null) {
            jdbc.close();
        }
        if (mongo != null) {
            TestMongo.close(mongo);
        }
    }

    @Test
    public void testCreateReadUpdateDelete() {
        Room room = entities.newRoom();
        Assert.assertTrue(rooms.create(room));
        Assert.assertEquals(EntityCatalog.ROOM.toMap(room),
                EntityCatalog.ROOM.toMap(rooms.findById(room.getId()).orElseThrow()));
        room.setDescription(null);
        room.setCapacity(20);
        Assert.assertTrue(rooms.update(room));
        Assert.assertEquals(20, rooms.findByField(Constants.FIELD_NAME, room.getName()).get(0).getCapacity());
        Assert.assertTrue(rooms.deleteById(room.getId()));
        Assert.assertFalse(rooms.findById(room.getId()).isPresent());
    }

    @Test
    public void testMissingId() {
        Room room = entities.newRoom();
        Assert.assertFalse(rooms.update(room));
        room.setId(MISSING_ID);
        Assert.assertFalse(rooms.update(room));
        Assert.assertFalse(rooms.deleteById(MISSING_ID));
        Assert.assertFalse(rooms.findById(MISSING_ID).isPresent());
        Assert.assertTrue(rooms.findByField(Constants.FIELD_NAME, "Нет такого").isEmpty());
    }

    @Test
    public void testNullArguments() {
        Assert.assertFalse(rooms.create(null));
        Assert.assertFalse(rooms.update(null));
        Assert.assertFalse(rooms.deleteById(null));
        Assert.assertFalse(rooms.findById(null).isPresent());
    }

    @Test
    public void testCount() {
        Assert.assertEquals(0, rooms.count());
        rooms.create(entities.newRoom());
        rooms.create(entities.newRoom());
        Assert.assertEquals(2, rooms.count());
        Assert.assertEquals(2, rooms.findAll().size());
    }

    @Test
    public void testIdAfterExplicitId() {
        Room first = entities.newRoom();
        first.setId(50L);
        Assert.assertTrue(rooms.create(first));
        Room duplicate = entities.newRoom();
        duplicate.setId(50L);
        Assert.assertFalse(rooms.create(duplicate));
        Room next = entities.newRoom();
        Assert.assertTrue(rooms.create(next));
        Assert.assertTrue(next.getId() > 50L);
    }

    @Test
    public void testHistory() {
        HistoryContent content = TestHistory.newContent("addRoom");
        Assert.assertTrue(history.create(content));
        Assert.assertFalse(history.create(content));
        Assert.assertEquals(content.getObject(), history.findById(content.getId()).orElseThrow().getObject());
        Assert.assertFalse(history.findById(UUID.randomUUID()).isPresent());
    }
}