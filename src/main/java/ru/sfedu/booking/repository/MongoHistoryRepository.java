package ru.sfedu.booking.repository;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.log4j.Logger;
import org.bson.Document;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;

public class MongoHistoryRepository extends MongoEntityRepository<HistoryContent, UUID> implements HistoryRepository {

    private static final Logger log = Logger.getLogger(MongoHistoryRepository.class);

    public MongoHistoryRepository(MongoDatabase database, String collectionName) {
        this(database, collectionName, new RollbackJournal());
    }

    public MongoHistoryRepository(MongoDatabase database, String collectionName, RollbackJournal journal) {
        super(database, collectionName, EntityCatalog.HISTORY, journal);
    }

    @Override
    public List<HistoryContent> findByClassName(String className) {
        return findByField(Constants.HISTORY_FIELD_CLASS_NAME, className);
    }

    @Override
    public List<HistoryContent> findByMethodName(String methodName) {
        return findByField(Constants.HISTORY_FIELD_METHOD_NAME, methodName);
    }

    @Override
    public List<HistoryContent> findByActor(String actor) {
        return findByField(Constants.HISTORY_FIELD_ACTOR, actor);
    }

    @Override
    public List<HistoryContent> findByStatus(HistoryStatus status) {
        return findByField(Constants.HISTORY_FIELD_STATUS, status == null ? null : status.name());
    }

    @Override
    public List<HistoryContent> findByCreatedDateBetween(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null || from.isAfter(to)) {
            log.error("findByCreatedDateBetween[0]: wrong date range, from = " + from + ", to = " + to);
            return new ArrayList<>();
        }
        return find(Filters.and(
                Filters.gte(Constants.HISTORY_FIELD_CREATED_DATE, toDate(from)),
                Filters.lte(Constants.HISTORY_FIELD_CREATED_DATE, toDate(to))));
    }

    @Override
    protected String sortField() {
        return Constants.HISTORY_FIELD_CREATED_DATE;
    }

    @Override
    protected Object toKey(UUID id) {
        return id.toString();
    }

    @Override
    protected Document toDocument(HistoryContent entity) {
        return new Document(Constants.MONGO_FIELD_ID, toKey(entity.getId()))
                .append(Constants.HISTORY_FIELD_CLASS_NAME, entity.getClassName())
                .append(Constants.HISTORY_FIELD_CREATED_DATE, toDate(entity.getCreatedDate()))
                .append(Constants.HISTORY_FIELD_ACTOR, entity.getActor())
                .append(Constants.HISTORY_FIELD_METHOD_NAME, entity.getMethodName())
                .append(Constants.HISTORY_FIELD_OBJECT, entity.getObject() == null ? null : new Document(entity.getObject()))
                .append(Constants.HISTORY_FIELD_STATUS, entity.getStatus() == null ? null : entity.getStatus().name());
    }

    @Override
    protected HistoryContent fromDocument(Document document) {
        HistoryContent entity = new HistoryContent();
        entity.setId(UUID.fromString(document.getString(Constants.MONGO_FIELD_ID)));
        entity.setClassName(document.getString(Constants.HISTORY_FIELD_CLASS_NAME));
        entity.setCreatedDate(toLocalDateTime(document.getDate(Constants.HISTORY_FIELD_CREATED_DATE)));
        entity.setActor(document.getString(Constants.HISTORY_FIELD_ACTOR));
        entity.setMethodName(document.getString(Constants.HISTORY_FIELD_METHOD_NAME));
        Document object = document.get(Constants.HISTORY_FIELD_OBJECT, Document.class);
        entity.setObject(object == null ? null : toPlainMap(object));
        String status = document.getString(Constants.HISTORY_FIELD_STATUS);
        entity.setStatus(status == null ? null : HistoryStatus.valueOf(status));
        return entity;
    }

    private Map<String, Object> toPlainMap(Map<?, ?> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        source.forEach((key, value) -> result.put(String.valueOf(key), toPlainValue(value)));
        return result;
    }

    private Object toPlainValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            return toPlainMap(map);
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>();
            for (Object item : list) {
                result.add(toPlainValue(item));
            }
            return result;
        }
        return value;
    }

    private Date toDate(LocalDateTime value) {
        return value == null ? null : Date.from(value.atZone(ZoneId.systemDefault()).toInstant());
    }

    private LocalDateTime toLocalDateTime(Date value) {
        return value == null ? null : LocalDateTime.ofInstant(value.toInstant(), ZoneId.systemDefault());
    }
}