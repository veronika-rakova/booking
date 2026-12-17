package ru.sfedu.booking.repository;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

public class RollbackJournalTest {

    private final RollbackJournal journal = new RollbackJournal();
    private final List<String> undone = new ArrayList<>();

    @Test
    public void testSuccessDoesNotUndo() {
        Assert.assertEquals("ok", journal.run(() -> {
            Assert.assertTrue(journal.isActive());
            journal.onRollback(() -> undone.add("first"));
            return "ok";
        }));
        Assert.assertTrue(undone.isEmpty());
        Assert.assertFalse(journal.isActive());
    }

    @Test
    public void testFailureUndoesInReverseOrder() {
        Assert.assertThrows(IllegalStateException.class, () -> journal.run(() -> {
            journal.onRollback(() -> undone.add("first"));
            journal.onRollback(() -> undone.add("second"));
            throw new IllegalStateException("failure");
        }));
        Assert.assertEquals(List.of("second", "first"), undone);
    }

    @Test
    public void testBrokenUndoDoesNotStopOthers() {
        IllegalStateException failure = Assert.assertThrows(IllegalStateException.class, () -> journal.run(() -> {
            journal.onRollback(() -> undone.add("first"));
            journal.onRollback(() -> {
                throw new IllegalArgumentException("undo failed");
            });
            throw new IllegalStateException("failure");
        }));
        Assert.assertEquals(List.of("first"), undone);
        Assert.assertEquals(1, failure.getSuppressed().length);
    }

    @Test
    public void testOutsideOfTransactionNothingIsRemembered() {
        journal.onRollback(() -> undone.add("outside"));
        Assert.assertThrows(IllegalStateException.class, () -> journal.run(() -> {
            throw new IllegalStateException("failure");
        }));
        Assert.assertTrue(undone.isEmpty());
    }
}