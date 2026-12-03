package ru.sfedu.booking.repository;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;
import org.bson.Document;
import org.bson.codecs.configuration.CodecConfigurationException;
import org.bson.conversions.Bson;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.result.DeleteResult;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.utils.ConfigurationUtil;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

public class MongoHistoryRepository implements HistoryRepository, AutoCloseable {

    private static final Logger log = Logger.getLogger(MongoHistoryRepository.class);

    private MongoClient client;
    private MongoCollection<Document> collection;
    private String databaseName;

    public MongoHistoryRepository() {
        this(new PropertiesConfigurationUtil(), Constants.MONGO_DATABASE, Constants.MONGO_COLLECTION);
    }

    public MongoHistoryRepository(ConfigurationUtil config, String databaseKey, String collectionKey) {
        log.debug("MongoHistoryRepository[0]: start, config = " + config.getConfigPath()
                + ", databaseKey = " + databaseKey + ", collectionKey = " + collectionKey);
        Optional<String> host = config.getString(Constants.MONGO_HOST);
        Optional<Integer> port = config.getInt(Constants.MONGO_PORT);
        Optional<Integer> timeout = config.getInt(Constants.MONGO_TIMEOUT_MS);
        Optional<String> database = config.getString(databaseKey);
        Optional<String> collectionName = config.getString(collectionKey);
        if (host.isEmpty() || port.isEmpty() || timeout.isEmpty() || database.isEmpty() || collectionName.isEmpty()) {
            log.error("MongoHistoryRepository[1]: connection parameters are missing in configuration");
            return;
        }
        String uri = String.format(Constants.MONGO_URI_TEMPLATE, host.get(), port.get(), timeout.get());
        log.debug("MongoHistoryRepository[2]: uri = " + uri + ", database = " + database.get()
                + ", collection = " + collectionName.get());
        try {
            this.client = MongoClients.create(uri);
            this.databaseName = database.get();
            this.collection = client.getDatabase(databaseName).getCollection(collectionName.get());
            log.info("MongoHistoryRepository[3]: repository created for " + databaseName + "." + collectionName.get());
        } catch (MongoException | IllegalArgumentException e) {
            log.error("MongoHistoryRepository[4]: cannot create client: " + e.getMessage());
            this.client = null;
            this.collection = null;
        }
    }

    public boolean isAvailable() {
        log.debug("isAvailable[0]: start");
        if (collection == null) {
            log.warn("isAvailable[1]: repository is not initialized");
            return false;
        }
        try {
            client.getDatabase(databaseName).runCommand(new Document(Constants.MONGO_PING_COMMAND, 1));
            log.info("isAvailable[2]: MongoDB is available");
            return true;
        } catch (MongoException e) {
            log.error("isAvailable[3]: MongoDB is not available: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean save(HistoryContent entity) {
        log.debug("save[0]: start, id = " + (entity == null ? null : entity.getId()));
        if (collection == null || entity == null || entity.getId() == null) {
            log.error("save[1]: repository is not initialized or entity/id is null");
            return false;
        }
        try {
            Document document = toDocument(entity);
            log.debug("save[2]: document = " + document.toJson());
            collection.replaceOne(Filters.eq(Constants.HISTORY_FIELD_ID, entity.getId().toString()), document,
                    new ReplaceOptions().upsert(true));
            log.info("save[3]: history saved, id = " + entity.getId() + ", class = " + entity.getClassName()
                    + ", method = " + entity.getMethodName());
            return true;
        } catch (MongoException | CodecConfigurationException e) {
            log.error("save[4]: cannot save history: " + e.getMessage());
            return false;
        }
    }

    @Override
    public Optional<HistoryContent> findById(UUID id) {
        log.debug("findById[0]: start, id = " + id);
        if (collection == null || id == null) {
            log.error("findById[1]: repository is not initialized or id is null");
            return Optional.empty();
        }
        try {
            Document document = collection.find(Filters.eq(Constants.HISTORY_FIELD_ID, id.toString())).first();
            if (document == null) {
                log.warn("findById[2]: history not found, id = " + id);
                return Optional.empty();
            }
            Optional<HistoryContent> result = fromDocument(document);
            log.debug("findById[3]: found = " + result.isPresent());
            return result;
        } catch (MongoException e) {
            log.error("findById[4]: " + e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public List<HistoryContent> findAll() {
        log.debug("findAll[0]: start");
        return findByFilter(new Document());
    }

    @Override
    public boolean deleteById(UUID id) {
        log.debug("deleteById[0]: start, id = " + id);
        if (collection == null || id == null) {
            log.error("deleteById[1]: repository is not initialized or id is null");
            return false;
        }
        try {
            DeleteResult result = collection.deleteOne(Filters.eq(Constants.HISTORY_FIELD_ID, id.toString()));
            log.debug("deleteById[2]: deleted count = " + result.getDeletedCount());
            if (result.getDeletedCount() == 0) {
                log.warn("deleteById[3]: history not found, id = " + id);
                return false;
            }
            log.info("deleteById[4]: history deleted, id = " + id);
            return true;
        } catch (MongoException e) {
            log.error("deleteById[5]: " + e.getMessage());
            return false;
        }
    }

    @Override
    public long count() {
        log.debug("count[0]: start");
        if (collection == null) {
            log.error("count[1]: repository is not initialized");
            return 0;
        }
        try {
            long result = collection.countDocuments();
            log.debug("count[2]: result = " + result);
            return result;
        } catch (MongoException e) {
            log.error("count[3]: " + e.getMessage());
            return 0;
        }
    }

    @Override
    public List<HistoryContent> findByClassName(String className) {
        log.debug("findByClassName[0]: start, className = " + className);
        return findByField(Constants.HISTORY_FIELD_CLASS_NAME, className);
    }

    @Override
    public List<HistoryContent> findByMethodName(String methodName) {
        log.debug("findByMethodName[0]: start, methodName = " + methodName);
        return findByField(Constants.HISTORY_FIELD_METHOD_NAME, methodName);
    }

    @Override
    public List<HistoryContent> findByActor(String actor) {
        log.debug("findByActor[0]: start, actor = " + actor);
        return findByField(Constants.HISTORY_FIELD_ACTOR, actor);
    }

    @Override
    public List<HistoryContent> findByStatus(HistoryStatus status) {
        log.debug("findByStatus[0]: start, status = " + status);
        if (status == null) {
            log.error("findByStatus[1]: status is null");
            return new ArrayList<>();
        }
        return findByField(Constants.HISTORY_FIELD_STATUS, status.name());
    }

    @Override
    public List<HistoryContent> findByCreatedDateBetween(LocalDateTime from, LocalDateTime to) {
        log.debug("findByCreatedDateBetween[0]: start, from = " + from + ", to = " + to);
        if (from == null || to == null || from.isAfter(to)) {
            log.error("findByCreatedDateBetween[1]: wrong date range, from = " + from + ", to = " + to);
            return new ArrayList<>();
        }
        return findByFilter(Filters.and(
                Filters.gte(Constants.HISTORY_FIELD_CREATED_DATE, toDate(from)),
                Filters.lte(Constants.HISTORY_FIELD_CREATED_DATE, toDate(to))));
    }

    @Override
    public long deleteAll() {
        log.debug("deleteAll[0]: start");
        if (collection == null) {
            log.error("deleteAll[1]: repository is not initialized");
            return 0;
        }
        try {
            long deleted = collection.deleteMany(new Document()).getDeletedCount();
            log.info("deleteAll[2]: deleted count = " + deleted);
            return deleted;
        } catch (MongoException e) {
            log.error("deleteAll[3]: " + e.getMessage());
            return 0;
        }
    }

    @Override
    public void close() {
        log.debug("close[0]: start");
        if (client != null) {
            client.close();
            log.info("close[1]: MongoDB client closed");
        }
    }

    private List<HistoryContent> findByField(String field, String value) {
        log.debug("findByField[0]: field = " + field + ", value = " + value);
        if (value == null) {
            log.error("findByField[1]: value is null");
            return new ArrayList<>();
        }
        return findByFilter(Filters.eq(field, value));
    }

    private List<HistoryContent> findByFilter(Bson filter) {
        log.debug("findByFilter[0]: filter = " + filter);
        if (collection == null) {
            log.error("findByFilter[1]: repository is not initialized");
            return new ArrayList<>();
        }
        try {
            List<Document> documents = collection.find(filter)
                    .sort(Sorts.ascending(Constants.HISTORY_FIELD_CREATED_DATE))
                    .into(new ArrayList<>());
            List<HistoryContent> result = documents.stream()
                    .map(this::fromDocument)
                    .flatMap(Optional::stream)
                    .collect(Collectors.toList());
            log.debug("findByFilter[2]: found = " + result.size());
            return result;
        } catch (MongoException e) {
            log.error("findByFilter[3]: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    private Document toDocument(HistoryContent entity) {
        return new Document(Constants.HISTORY_FIELD_ID, entity.getId().toString())
                .append(Constants.HISTORY_FIELD_CLASS_NAME, entity.getClassName())
                .append(Constants.HISTORY_FIELD_CREATED_DATE, toDate(entity.getCreatedDate()))
                .append(Constants.HISTORY_FIELD_ACTOR, entity.getActor())
                .append(Constants.HISTORY_FIELD_METHOD_NAME, entity.getMethodName())
                .append(Constants.HISTORY_FIELD_OBJECT, entity.getObject() == null ? null : new Document(entity.getObject()))
                .append(Constants.HISTORY_FIELD_STATUS, entity.getStatus() == null ? null : entity.getStatus().name());
    }

    private Optional<HistoryContent> fromDocument(Document document) {
        try {
            HistoryContent entity = new HistoryContent();
            entity.setId(UUID.fromString(document.getString(Constants.HISTORY_FIELD_ID)));
            entity.setClassName(document.getString(Constants.HISTORY_FIELD_CLASS_NAME));
            entity.setCreatedDate(toLocalDateTime(document.getDate(Constants.HISTORY_FIELD_CREATED_DATE)));
            entity.setActor(document.getString(Constants.HISTORY_FIELD_ACTOR));
            entity.setMethodName(document.getString(Constants.HISTORY_FIELD_METHOD_NAME));
            Document object = document.get(Constants.HISTORY_FIELD_OBJECT, Document.class);
            entity.setObject(object == null ? null : toPlainMap(object));
            String status = document.getString(Constants.HISTORY_FIELD_STATUS);
            entity.setStatus(status == null ? null : HistoryStatus.valueOf(status));
            return Optional.of(entity);
        } catch (IllegalArgumentException | ClassCastException | NullPointerException e) {
            log.error("fromDocument[0]: wrong document " + document.toJson() + ": " + e.getMessage());
            return Optional.empty();
        }
    }

    private Map<String, Object> toPlainMap(Map<?, ?> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        source.forEach((key, value) -> result.put(String.valueOf(key), toPlainValue(value)));
        return result;
    }

    private Object toPlainValue(Object value) {
        if (value instanceof Map) {
            return toPlainMap((Map<?, ?>) value);
        }
        if (value instanceof List) {
            return ((List<?>) value).stream()
                    .map(this::toPlainValue)
                    .collect(Collectors.toList());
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