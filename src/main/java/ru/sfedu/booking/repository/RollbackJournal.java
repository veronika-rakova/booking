package ru.sfedu.booking.repository;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;

import org.apache.log4j.Logger;

public class RollbackJournal {

    private static final Logger log = Logger.getLogger(RollbackJournal.class);

    private final Deque<Runnable> undoActions = new ArrayDeque<>();
    private boolean active;

    public <R> R run(Supplier<R> action) {
        if (active) {
            return action.get();
        }
        active = true;
        try {
            return action.get();
        } catch (RuntimeException e) {
            rollback(e);
            throw e;
        } finally {
            undoActions.clear();
            active = false;
        }
    }

    public boolean isActive() {
        return active;
    }

    public void onRollback(Runnable undoAction) {
        if (active) {
            undoActions.push(undoAction);
        }
    }

    private void rollback(RuntimeException cause) {
        log.warn("rollback[0]: changes to undo = " + undoActions.size() + ", reason: " + cause.getMessage());
        while (!undoActions.isEmpty()) {
            try {
                undoActions.pop().run();
            } catch (RuntimeException e) {
                log.error("rollback[1]: change is not undone: " + e.getMessage());
                cause.addSuppressed(e);
            }
        }
    }
}