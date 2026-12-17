package ru.sfedu.booking.service;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.apache.log4j.Logger;

import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.repository.DataStorage;

public class AuditedExecutor {

    private static final Logger log = Logger.getLogger(AuditedExecutor.class);

    private final DataStorage storage;
    private final HistoryRecorder recorder;

    public AuditedExecutor(DataStorage storage, HistoryRecorder recorder) {
        this.storage = storage;
        this.recorder = recorder;
    }

    public <T> Optional<T> execute(String name, Class<?> type, Object request, Supplier<Optional<T>> operation) {
        return inTransaction(name, type, request, () -> {
            Optional<T> result = operation.get();
            if (result.isPresent()) {
                recorder.record(name, type, result.get(), HistoryStatus.SUCCESS);
            } else {
                recorder.record(name, type, request, HistoryStatus.FAULT);
            }
            return result;
        });
    }

    public <T> List<T> executeAll(String name, Class<T> type, Supplier<List<T>> operation) {
        return inTransaction(name, type, null, () -> {
            List<T> result = operation.get();
            for (T entity : result) {
                recorder.record(name, type, entity, HistoryStatus.SUCCESS);
            }
            return result;
        });
    }

    private <R> R inTransaction(String name, Class<?> type, Object request, Supplier<R> operation) {
        log.debug("inTransaction[0]: start, operation = " + name);
        try {
            return storage.inTransaction(operation);
        } catch (DataSourceException e) {
            log.error("inTransaction[1]: " + name + " is cancelled, all its changes are undone: " + e.getMessage());
            recordFailure(name, type, request, e);
            throw e;
        }
    }

    private void recordFailure(String name, Class<?> type, Object request, DataSourceException cause) {
        try {
            recorder.record(name, type, request, HistoryStatus.FAULT);
        } catch (DataSourceException e) {
            log.error("recordFailure[0]: failure of " + name + " is not written to history: " + e.getMessage());
            cause.addSuppressed(e);
        }
    }
}