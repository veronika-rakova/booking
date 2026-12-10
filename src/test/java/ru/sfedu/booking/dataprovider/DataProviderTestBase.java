package ru.sfedu.booking.dataprovider;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;

public abstract class DataProviderTestBase {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    protected Path file;
    protected IDataProvider provider;

    protected abstract IDataProvider createProvider(String path);

    protected abstract IDataProvider createDefaultProvider();

    protected abstract String getFileName();

    protected abstract String getDefaultPath();

    @Before
    public void setUp() {
        file = folder.getRoot().toPath().resolve("data").resolve(getFileName());
        provider = createProvider(file.toString());
    }

    protected Room createRoom(Long id, String name) {
        Room room = new Room();
        room.setId(id);
        room.setName(name);
        room.setDescription("Переговорная, 2 этаж, \"окна во двор\"");
        room.setCapacity(12);
        room.setFloor(2);
        room.setBuilding("Корпус А");
        room.setHourlyRate(new BigDecimal("1234.50"));
        room.setStatus(RoomStatus.MAINTENANCE);
        room.setAreaSqm(25.75);
        room.setHasProjector(true);
        room.setHasWhiteboard(false);
        room.setCreatedAt(LocalDateTime.of(2026, 12, 1, 9, 30, 15));
        return room;
    }

    protected void assertRoomEquals(Room expected, Room actual) {
        Assert.assertEquals(expected.getId(), actual.getId());
        Assert.assertEquals(expected.getName(), actual.getName());
        Assert.assertEquals(expected.getDescription(), actual.getDescription());
        Assert.assertEquals(expected.getCapacity(), actual.getCapacity());
        Assert.assertEquals(expected.getFloor(), actual.getFloor());
        Assert.assertEquals(expected.getBuilding(), actual.getBuilding());
        Assert.assertEquals(expected.getHourlyRate(), actual.getHourlyRate());
        Assert.assertEquals(expected.getStatus(), actual.getStatus());
        Assert.assertEquals(expected.getAreaSqm(), actual.getAreaSqm(), 0.0);
        Assert.assertEquals(expected.hasProjector(), actual.hasProjector());
        Assert.assertEquals(expected.hasWhiteboard(), actual.hasWhiteboard());
        Assert.assertEquals(expected.getCreatedAt(), actual.getCreatedAt());
    }

    @Test
    public void testDefaultPathFromConfiguration() {
        IDataProvider defaultProvider = createDefaultProvider();
        System.out.println(getClass().getSimpleName() + " default path: " + defaultProvider.getFilePath());
        Assert.assertEquals(Paths.get(getDefaultPath()), Paths.get(defaultProvider.getFilePath()));
    }

    @Test
    public void testInitDataSourceKeepsData() {
        Assert.assertFalse(Files.exists(file));
        provider.initDataSource();
        Assert.assertTrue(Files.exists(file));
        Assert.assertTrue(provider.getAllRecords().isEmpty());
        provider.saveRecord(createRoom(null, "Синяя"));
        provider.initDataSource();
        List<Room> rooms = provider.getAllRecords();
        System.out.println(getClass().getSimpleName() + " records after second init: " + rooms.size());
        Assert.assertEquals(1, rooms.size());
    }

    @Test
    public void testCreateAndReadRecord() throws Exception {
        provider.initDataSource();
        Room room = createRoom(null, "Синяя");
        Room saved = provider.saveRecord(room);
        Optional<Room> found = provider.getRecordById(saved.getId());
        System.out.println(getClass().getSimpleName() + " file content:\n" + Files.readString(file));
        Assert.assertEquals(Long.valueOf(1L), saved.getId());
        Assert.assertTrue(found.isPresent());
        assertRoomEquals(room, found.get());
        Assert.assertEquals(new BigDecimal("1234.50"), found.get().getHourlyRate());
    }

    @Test
    public void testUpdateRecord() {
        provider.initDataSource();
        Room room = provider.saveRecord(createRoom(null, "Синяя"));
        room.setName("Зелёная");
        room.setHourlyRate(new BigDecimal("999.99"));
        room.setStatus(RoomStatus.AVAILABLE);
        room.setHasWhiteboard(true);
        provider.saveRecord(room);
        Room found = provider.getRecordById(room.getId()).orElseThrow();
        System.out.println(getClass().getSimpleName() + " updated: " + found.getName() + ", " + found.getHourlyRate()
                + ", " + found.getStatus());
        Assert.assertEquals(1, provider.getAllRecords().size());
        assertRoomEquals(room, found);
    }

    @Test
    public void testDeleteExistingRecord() {
        provider.initDataSource();
        Room room = provider.saveRecord(createRoom(null, "Синяя"));
        boolean deleted = provider.deleteRecord(room);
        System.out.println(getClass().getSimpleName() + " deleted existing: " + deleted);
        Assert.assertTrue(deleted);
        Assert.assertFalse(provider.getRecordById(room.getId()).isPresent());
    }

    @Test
    public void testDeleteMissingRecord() {
        provider.initDataSource();
        provider.saveRecord(createRoom(null, "Синяя"));
        boolean deleted = provider.deleteRecord(createRoom(100L, "Нет такой"));
        System.out.println(getClass().getSimpleName() + " deleted missing: " + deleted);
        Assert.assertFalse(deleted);
        Assert.assertEquals(1, provider.getAllRecords().size());
    }

    @Test
    public void testGetMissingRecord() {
        provider.initDataSource();
        Optional<Room> found = provider.getRecordById(100L);
        System.out.println(getClass().getSimpleName() + " missing record: " + found);
        Assert.assertFalse(found.isPresent());
    }

    @Test
    public void testSaveSeveralRecords() {
        provider.initDataSource();
        provider.saveRecord(createRoom(null, "Синяя"));
        provider.saveRecord(createRoom(null, "Зелёная"));
        provider.saveRecord(createRoom(10L, "Красная"));
        Room next = provider.saveRecord(createRoom(null, "Жёлтая"));
        List<Room> rooms = provider.getAllRecords();
        System.out.println(getClass().getSimpleName() + " records: " + rooms.size() + ", next id: " + next.getId());
        Assert.assertEquals(4, rooms.size());
        Assert.assertEquals(Long.valueOf(11L), next.getId());
        Assert.assertEquals("Зелёная", provider.getRecordById(2L).orElseThrow().getName());
    }

    @Test(expected = DataSourceException.class)
    public void testSaveNullRecord() {
        provider.initDataSource();
        provider.saveRecord(null);
    }
}