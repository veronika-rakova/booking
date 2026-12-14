package ru.sfedu.booking.repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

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
import ru.sfedu.booking.model.rooms.Room;

@RunWith(Parameterized.class)
public class FileRecordStoreTest {

    @Parameterized.Parameter
    public StorageType type;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private Path directory;
    private Path roomsFile;

    @Parameterized.Parameters(name = "{0}")
    public static List<StorageType> types() {
        return Arrays.asList(StorageType.CSV, StorageType.XML);
    }

    @Before
    public void setUp() {
        directory = folder.getRoot().toPath().resolve("new");
        roomsFile = directory.resolve("rooms." + type.name().toLowerCase());
    }

    private DataStorage open() {
        return type == StorageType.CSV ? DataStorage.csv(directory) : DataStorage.xml(directory);
    }

    private Room newRoom() {
        return new TestEntities(new BookingClient(DataStorage.inMemory())).newRoom();
    }

    @Test
    public void testDataSurvivesRestart() {
        Room room = newRoom();
        room.setDescription("Запятая, \"кавычки\", <скобки> & \\ и\nвторая строка");
        Assert.assertTrue(open().repository(Room.class).create(room));
        Assert.assertTrue(Files.exists(roomsFile));
        Room found = open().repository(Room.class).findById(room.getId()).orElseThrow();
        Assert.assertEquals(EntityCatalog.ROOM.toMap(room), EntityCatalog.ROOM.toMap(found));
    }

    @Test
    public void testNewIdAfterRestart() {
        Room first = newRoom();
        first.setId(7L);
        open().repository(Room.class).create(first);
        Room second = newRoom();
        open().repository(Room.class).create(second);
        Assert.assertEquals(Long.valueOf(8), second.getId());
    }

    @Test
    public void testMissingFileIsEmptyStorage() {
        Assert.assertTrue(open().repository(Room.class).findAll().isEmpty());
        Assert.assertFalse(Files.exists(roomsFile));
    }

    @Test
    public void testBrokenFile() throws IOException {
        Files.createDirectories(directory);
        Files.write(roomsFile, "\"id\",\"capacity\"\n\"1\"\n<table>".getBytes(StandardCharsets.UTF_8));
        EntityRepository<Room, Long> rooms = open().repository(Room.class);
        Assert.assertThrows(DataSourceException.class, rooms::findAll);
        Assert.assertThrows(DataSourceException.class, () -> rooms.create(newRoom()));
    }

    @Test
    public void testWrongValueInFile() throws IOException {
        Room room = newRoom();
        EntityRepository<Room, Long> rooms = open().repository(Room.class);
        rooms.create(room);
        String text = new String(Files.readAllBytes(roomsFile), StandardCharsets.UTF_8);
        Files.write(roomsFile, text.replace("AVAILABLE", "BROKEN").getBytes(StandardCharsets.UTF_8));
        Assert.assertThrows(DataSourceException.class, rooms::findAll);
    }

    @Test
    public void testDirectoryIsFile() throws IOException {
        Files.write(directory, new byte[0]);
        EntityRepository<Room, Long> rooms = open().repository(Room.class);
        Assert.assertThrows(DataSourceException.class, () -> rooms.create(newRoom()));
    }
}