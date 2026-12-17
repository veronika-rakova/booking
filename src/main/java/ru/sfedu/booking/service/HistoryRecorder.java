package ru.sfedu.booking.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.repository.EntityRepository;
import ru.sfedu.booking.utils.JsonConverter;

public class HistoryRecorder {

    private static final Logger log = Logger.getLogger(HistoryRecorder.class);

    private final EntityRepository<HistoryContent, UUID> repository;

    public HistoryRecorder(EntityRepository<HistoryContent, UUID> repository) {
        this.repository = repository;
    }

    public void record(String methodName, Class<?> type, Object object, HistoryStatus status) {
        HistoryContent content = new HistoryContent(type.getSimpleName(), methodName, snapshot(methodName, object), status);
        if (!repository.create(content)) {
            throw failure(methodName, null);
        }
        log.debug("record[0]: method = " + methodName + ", class = " + type.getSimpleName() + ", status = " + status);
    }

    private Map<String, Object> snapshot(String methodName, Object object) {
        try {
            Map<String, Object> result = JsonConverter.objectToMap(object);
            removePasswordHash(result);
            return result;
        } catch (ClassCastException e) {
            throw failure(methodName, e);
        }
    }

    private DataSourceException failure(String methodName, Exception cause) {
        String message = String.format(Constants.ERROR_HISTORY, methodName);
        log.error("failure[0]: " + message);
        return new DataSourceException(message, cause);
    }

    private void removePasswordHash(Object value) {
        if (value instanceof Map<?, ?> map) {
            map.remove(Constants.FIELD_PASSWORD_HASH);
            map.values().forEach(this::removePasswordHash);
        } else if (value instanceof List<?> list) {
            list.forEach(this::removePasswordHash);
        }
    }
}