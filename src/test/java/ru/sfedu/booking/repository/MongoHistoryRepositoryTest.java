package ru.sfedu.booking.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.apache.log4j.Logger;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import ru.sfedu.booking.BookingClient;
import ru.sfedu.booking.Constants;
import ru.sfedu.booking.HistoryTestData;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.utils.JsonConverter;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class MongoHistoryRepositoryTest {

    private static final Logger log = Logger.getLogger(MongoHistoryRepositoryTest.class);

    private static MongoHistoryRepository repository;
    private static boolean mongoAvailable;

    @BeforeClass
    public static void setUpClass() {
        repository = new MongoHistoryRepository(new PropertiesConfigurationUtil(),
                Constants.MONGO_TEST_DATABASE, Constants.MONGO_TEST_COLLECTION);
        mongoAvailable = repository.isAvailable();
        if (!mongoAvailable) {
            log.warn("MongoDB is not available, MongoHistoryRepositoryTest is skipped");
            System.out.println("MongoDB is not available, MongoHistoryRepositoryTest is skipped");
        }
        Assume.assumeTrue("MongoDB is not available", mongoAvailable);
    }

    @AfterClass
    public static void tearDownClass() {
        if (repository != null) {
            repository.close();
        }
    }

    @Before
    public void setUp() {
        repository.deleteAll();
    }

    private HistoryContent history(String className, String methodName, String actor, HistoryStatus status,
                                   LocalDateTime createdDate) {
        HistoryContent content = new HistoryContent(className, methodName,
                JsonConverter.objectToMap(HistoryTestData.createRoom()), status);
        content.setActor(actor);
        content.setCreatedDate(createdDate);
        return content;
    }

    private void saveSamples() {
        Assert.assertTrue(repository.save(history("Room", "addRoom", Constants.DEFAULT_ACTOR, HistoryStatus.SUCCESS,
                LocalDateTime.of(2026, 12, 1, 10, 0))));
        Assert.assertTrue(repository.save(history("Room", "updateRoom", "admin", HistoryStatus.FAULT,
                LocalDateTime.of(2026, 12, 2, 10, 0))));
        Assert.assertTrue(repository.save(history("Booking", "createBooking", "alice", HistoryStatus.SUCCESS,
                LocalDateTime.of(2026, 12, 3, 10, 0))));
    }

    @Test
    public void testSaveAndFindById() {
        HistoryContent content = new HistoryContent("Room", "addRoom",
                JsonConverter.objectToMap(HistoryTestData.createRoom()), HistoryStatus.SUCCESS);
        Assert.assertTrue(repository.save(content));
        Optional<HistoryContent> found = repository.findById(content.getId());
        System.out.println("Saved history: " + content.getId() + ", found: " + found.isPresent());
        Assert.assertTrue(found.isPresent());
        HistoryContent result = found.get();
        System.out.println("Found object: " + result.getObject());
        Assert.assertEquals(content.getId(), result.getId());
        Assert.assertEquals("Room", result.getClassName());
        Assert.assertEquals(content.getCreatedDate(), result.getCreatedDate());
        Assert.assertEquals(Constants.DEFAULT_ACTOR, result.getActor());
        Assert.assertEquals("addRoom", result.getMethodName());
        Assert.assertEquals(HistoryStatus.SUCCESS, result.getStatus());
        Assert.assertEquals(content.getObject(), result.getObject());
    }

    @Test
    public void testSaveBookingSnapshotAfterOperation() {
        BookingClient api = new BookingClient();
        Booking booking = HistoryTestData.createBooking();
        Optional<Booking> cancelled = api.cancelBooking(booking, "Изменились планы", HistoryTestData.NOW);
        Assert.assertTrue(cancelled.isPresent());
        HistoryContent content = new HistoryContent(booking.getClass().getSimpleName(), "cancelBooking",
                JsonConverter.objectToMap(cancelled.get()), HistoryStatus.SUCCESS);
        Assert.assertTrue(repository.save(content));

        HistoryContent found = repository.findById(content.getId()).orElseThrow();
        Map<String, Object> snapshot = found.getObject();
        System.out.println("Booking snapshot from MongoDB: " + snapshot);
        Assert.assertEquals("Booking", found.getClassName());
        Assert.assertEquals("CANCELLED", snapshot.get("status"));
        Assert.assertEquals(content.getObject(), snapshot);
        Booking restored = JsonConverter.mapToObject(snapshot, Booking.class);
        Assert.assertEquals(BookingStatus.CANCELLED, restored.getStatus());
        Assert.assertEquals("Изменились планы", restored.getCancellationReason());
        Assert.assertEquals(booking.getPayment().getAmount(), restored.getPayment().getAmount());
    }

    @Test
    public void testFindAllAndCount() {
        saveSamples();
        List<HistoryContent> all = repository.findAll();
        System.out.println("All history: " + all.size() + ", count = " + repository.count());
        Assert.assertEquals(3, all.size());
        Assert.assertEquals(3, repository.count());
        Assert.assertEquals("addRoom", all.get(0).getMethodName());
    }

    @Test
    public void testFindByClassName() {
        saveSamples();
        List<HistoryContent> rooms = repository.findByClassName("Room");
        System.out.println("History of Room: " + rooms.size());
        Assert.assertEquals(2, rooms.size());
    }

    @Test
    public void testFindByMethodName() {
        saveSamples();
        List<HistoryContent> result = repository.findByMethodName("createBooking");
        System.out.println("History of createBooking: " + result.size());
        Assert.assertEquals(1, result.size());
        Assert.assertEquals("Booking", result.get(0).getClassName());
    }

    @Test
    public void testFindByActor() {
        saveSamples();
        List<HistoryContent> system = repository.findByActor(Constants.DEFAULT_ACTOR);
        List<HistoryContent> admin = repository.findByActor("admin");
        System.out.println("History by system: " + system.size() + ", by admin: " + admin.size());
        Assert.assertEquals(1, system.size());
        Assert.assertEquals(1, admin.size());
    }

    @Test
    public void testFindByStatus() {
        saveSamples();
        List<HistoryContent> success = repository.findByStatus(HistoryStatus.SUCCESS);
        List<HistoryContent> fault = repository.findByStatus(HistoryStatus.FAULT);
        System.out.println("SUCCESS: " + success.size() + ", FAULT: " + fault.size());
        Assert.assertEquals(2, success.size());
        Assert.assertEquals(1, fault.size());
        Assert.assertEquals("updateRoom", fault.get(0).getMethodName());
    }

    @Test
    public void testFindByCreatedDateBetween() {
        saveSamples();
        List<HistoryContent> result = repository.findByCreatedDateBetween(
                LocalDateTime.of(2026, 12, 1, 12, 0), LocalDateTime.of(2026, 12, 3, 10, 0));
        System.out.println("History between dates: " + result.size());
        Assert.assertEquals(2, result.size());
        Assert.assertEquals("updateRoom", result.get(0).getMethodName());
        Assert.assertEquals("createBooking", result.get(1).getMethodName());
    }

    @Test
    public void testFindByWrongDateRange() {
        saveSamples();
        List<HistoryContent> result = repository.findByCreatedDateBetween(
                LocalDateTime.of(2026, 12, 3, 0, 0), LocalDateTime.of(2026, 12, 1, 0, 0));
        System.out.println("Wrong date range result: " + result.size());
        Assert.assertTrue(result.isEmpty());
    }

    @Test
    public void testDeleteById() {
        HistoryContent content = history("Room", "deleteRoom", Constants.DEFAULT_ACTOR, HistoryStatus.SUCCESS,
                LocalDateTime.of(2026, 12, 1, 10, 0));
        Assert.assertTrue(repository.save(content));
        boolean deleted = repository.deleteById(content.getId());
        boolean deletedAgain = repository.deleteById(content.getId());
        System.out.println("Deleted: " + deleted + ", deleted again: " + deletedAgain);
        Assert.assertTrue(deleted);
        Assert.assertFalse(deletedAgain);
        Assert.assertFalse(repository.findById(content.getId()).isPresent());
    }

    @Test
    public void testDeleteAll() {
        saveSamples();
        long deleted = repository.deleteAll();
        System.out.println("Deleted all: " + deleted);
        Assert.assertEquals(3, deleted);
        Assert.assertEquals(0, repository.count());
    }

    @Test
    public void testEmptyResult() {
        saveSamples();
        Optional<HistoryContent> missing = repository.findById(UUID.randomUUID());
        List<HistoryContent> unknownClass = repository.findByClassName("Unknown");
        List<HistoryContent> unknownActor = repository.findByActor("nobody");
        System.out.println("Empty results: " + missing.isPresent() + ", " + unknownClass.size() + ", " + unknownActor.size());
        Assert.assertFalse(missing.isPresent());
        Assert.assertTrue(unknownClass.isEmpty());
        Assert.assertTrue(unknownActor.isEmpty());
    }
}