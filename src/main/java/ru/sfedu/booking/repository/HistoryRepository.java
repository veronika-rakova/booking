package ru.sfedu.booking.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;

/**
 * Хранилище истории изменений: обычный CRUD плюс поиск по полям записи.
 */
public interface HistoryRepository extends MongoRepository<HistoryContent, UUID> {

    List<HistoryContent> findByClassName(String className);

    List<HistoryContent> findByMethodName(String methodName);

    List<HistoryContent> findByActor(String actor);

    List<HistoryContent> findByStatus(HistoryStatus status);

    List<HistoryContent> findByCreatedDateBetween(LocalDateTime from, LocalDateTime to);

    long deleteAll();
}