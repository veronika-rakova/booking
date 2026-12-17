package ru.sfedu.booking.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.repository.DataStorage;

public class AuditedExecutorTest {

    private DataStorage storage;
    private AuditedExecutor executor;
    private Room room;

    @Before
    public void setUp() {
        storage = DataStorage.inMemory();
        executor = new AuditedExecutor(storage, new HistoryRecorder(storage.history()));
        room = new Room();
        room.setName("Синяя");
    }

    private void assertRecorded(HistoryStatus... statuses) {
        List<HistoryContent> records = storage.history().findAll();
        Assert.assertEquals(statuses.length, records.size());
        for (int i = 0; i < statuses.length; i++) {
            Assert.assertEquals(statuses[i], records.get(i).getStatus());
        }
    }

    @Test
    public void testSuccess() {
        Assert.assertSame(room, executor.execute("addRoom", Room.class, null, () -> Optional.of(room)).orElseThrow());
        assertRecorded(HistoryStatus.SUCCESS);
        Assert.assertEquals("Синяя", storage.history().findAll().get(0).getObject().get("name"));
    }

    @Test
    public void testRefusal() {
        Assert.assertFalse(executor.execute("addRoom", Room.class, Map.of("id", 1), Optional::empty).isPresent());
        assertRecorded(HistoryStatus.FAULT);
    }

    @Test
    public void testFailureIsRecordedAndThrown() {
        Assert.assertThrows(DataSourceException.class, () -> executor.execute("addRoom", Room.class, room, () -> {
            storage.repository(Room.class).create(room);
            throw new DataSourceException("failure");
        }));
        Assert.assertEquals(0, storage.repository(Room.class).count());
        assertRecorded(HistoryStatus.FAULT);
    }

    @Test
    public void testExecuteAll() {
        Assert.assertEquals(2, executor.executeAll("close", Room.class, () -> List.of(room, room)).size());
        Assert.assertTrue(executor.executeAll("close", Room.class, List::of).isEmpty());
        assertRecorded(HistoryStatus.SUCCESS, HistoryStatus.SUCCESS);
    }

    @Test
    public void testExecuteAllFailure() {
        Assert.assertThrows(DataSourceException.class, () -> executor.executeAll("close", Room.class, () -> {
            throw new DataSourceException("failure");
        }));
        assertRecorded(HistoryStatus.FAULT);
    }
}