package ru.sfedu.booking.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.repository.MongoRepository;
import ru.sfedu.booking.utils.JsonConverter;

/**
 * Записывает в историю снимок объекта после операции. Сбой записи истории не прерывает саму операцию.
 */
public class HistoryRecorder {

    private static final Logger log = Logger.getLogger(HistoryRecorder.class);

    private final MongoRepository<HistoryContent, UUID> repository;

    public HistoryRecorder(MongoRepository<HistoryContent, UUID> repository) {
        this.repository = repository;
    }

    /**
     * Сохраняет запись истории.
     *
     * @param methodName имя операции
     * @param type       класс сущности, с которой работали
     * @param object     объект после операции, при отказе — параметры запроса
     * @param status     SUCCESS — выполнено, FAULT — отказ
     * @return true, если запись сохранена
     */
    public boolean record(String methodName, Class<?> type, Object object, HistoryStatus status) {
        String className = type.getSimpleName();
        try {
            Map<String, Object> snapshot = JsonConverter.objectToMap(object);
            removePasswordHash(snapshot);
            boolean saved = repository.create(new HistoryContent(className, methodName, snapshot, status));
            log.debug("record[0]: method = " + methodName + ", class = " + className + ", status = " + status
                    + ", saved = " + saved);
            return saved;
        } catch (DataSourceException | ClassCastException e) {
            log.error("record[1]: history is not saved for " + methodName + ": " + e.getMessage());
            return false;
        }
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