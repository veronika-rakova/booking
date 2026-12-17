package ru.sfedu.booking.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.apache.log4j.Logger;
import org.bson.Document;
import org.bson.codecs.configuration.CodecConfigurationException;
import org.bson.conversions.Bson;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;

public class MongoEntityRepository<T, ID> implements EntityRepository<T, ID> {

    private static final Logger log = Logger.getLogger(MongoEntityRepository.class);

    private final EntitySettings<T, ID> settings;
    private final String collectionName;
    private final MongoCollection<Document> collection;
    private final MongoCollection<Document> counters;

    private final RollbackJournal journal;

    public MongoEntityRepository(MongoDatabase database, String collectionName, EntitySettings<T, ID> settings,
                                 RollbackJournal journal) {
        this.journal = journal;
        this.settings = settings;
        this.collectionName = collectionName;
        this.collection = database.getCollection(collectionName);
        this.counters = database.getCollection(Constants.COLLECTION_COUNTERS);
    }

    @Override
    public boolean create(T entity) {
        if (entity == null) {
            log.error("create[0]: entity is null, collection = " + collectionName);
            return false;
        }
        return execute("create", () -> insert(entity));
    }

    private boolean insert(T entity) {
        boolean generated = settings.getId(entity) == null;
        if (generated) {
            settings.setId(entity, settings.newId(nextNumber()));
        }
        ID id = settings.getId(entity);
        try {
            collection.insertOne(toDocument(entity));
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
                throw e;
            }
            log.warn("insert[0]: id " + id + " already exists in " + collectionName);
            return false;
        }
        journal.onRollback(() -> execute("undoCreate", () -> collection.deleteOne(byId(id))));
        if (!generated && id instanceof Long) {
            raiseCounter(id);
        }
        log.info("insert[1]: created in " + collectionName + ", id = " + id);
        return true;
    }

    private long nextNumber() {
        Document counter = counters.findOneAndUpdate(
                Filters.eq(Constants.MONGO_FIELD_ID, collectionName),
                Updates.inc(Constants.MONGO_FIELD_COUNTER, 1L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
        return counter.getLong(Constants.MONGO_FIELD_COUNTER);
    }

    private void raiseCounter(ID id) {
        counters.updateOne(Filters.eq(Constants.MONGO_FIELD_ID, collectionName),
                Updates.max(Constants.MONGO_FIELD_COUNTER, id), new UpdateOptions().upsert(true));
    }

    @Override
    public Optional<T> findById(ID id) {
        if (id == null) {
            log.error("findById[0]: id is null, collection = " + collectionName);
            return Optional.empty();
        }
        return execute("findById", () -> {
            Document document = collection.find(byId(id)).first();
            if (document == null) {
                log.warn("findById[1]: id " + id + " not found in " + collectionName);
                return Optional.empty();
            }
            return Optional.of(fromDocument(document));
        });
    }

    @Override
    public List<T> findAll() {
        return find(new Document());
    }

    @Override
    public List<T> findByField(String field, Object value) {
        if (field == null || value == null) {
            log.error("findByField[0]: field or value is null, collection = " + collectionName);
            return new ArrayList<>();
        }
        return find(Filters.eq(field, value));
    }

    protected List<T> find(Bson filter) {
        return execute("find", () -> {
            List<T> result = new ArrayList<>();
            for (Document document : collection.find(Filters.and(ownType(), filter)).sort(Sorts.ascending(sortField()))) {
                result.add(fromDocument(document));
            }
            log.debug("find[0]: collection = " + collectionName + ", found = " + result.size());
            return result;
        });
    }

    @Override
    public boolean update(T entity) {
        if (entity == null || settings.getId(entity) == null) {
            log.error("update[0]: entity or its id is null, collection = " + collectionName);
            return false;
        }
        ID id = settings.getId(entity);
        Document previous = execute("update", () -> collection.findOneAndReplace(byId(id), toDocument(entity)));
        boolean updated = previous != null;
        if (updated) {
            journal.onRollback(() -> execute("undoUpdate", () -> collection.replaceOne(byId(id), previous)));
        }
        log.info("update[1]: collection = " + collectionName + ", id = " + id + ", updated = " + updated);
        return updated;
    }

    @Override
    public boolean deleteById(ID id) {
        if (id == null) {
            log.error("deleteById[0]: id is null, collection = " + collectionName);
            return false;
        }
        Document previous = execute("deleteById", () -> collection.findOneAndDelete(byId(id)));
        boolean deleted = previous != null;
        if (deleted) {
            journal.onRollback(() -> execute("undoDelete", () -> collection.insertOne(previous)));
        }
        log.info("deleteById[1]: collection = " + collectionName + ", id = " + id + ", deleted = " + deleted);
        return deleted;
    }

    public long deleteAll() {
        long deleted = execute("deleteAll", () -> collection.deleteMany(ownType()).getDeletedCount());
        log.info("deleteAll[0]: collection = " + collectionName + ", deleted = " + deleted);
        return deleted;
    }

    @Override
    public long count() {
        return execute("count", () -> collection.countDocuments(ownType()));
    }

    protected String sortField() {
        return Constants.MONGO_FIELD_ID;
    }

    protected Object toKey(ID id) {
        return id;
    }

    protected Document toDocument(T entity) {
        Document document = new Document(Constants.MONGO_FIELD_ID, toKey(settings.getId(entity)));
        document.putAll(settings.toMap(entity));
        return document;
    }

    @SuppressWarnings("unchecked")
    protected T fromDocument(Document document) {
        return settings.fromMap(document, (ID) document.get(Constants.MONGO_FIELD_ID));
    }

    private Bson byId(ID id) {
        return Filters.and(ownType(), Filters.eq(Constants.MONGO_FIELD_ID, toKey(id)));
    }

    private Bson ownType() {
        Optional<String> userType = settings.getUserType();
        return userType.isPresent() ? Filters.eq(Constants.JSON_USER_TYPE_PROPERTY, userType.get()) : new Document();
    }

    private <R> R execute(String operation, Supplier<R> action) {
        try {
            return action.get();
        } catch (MongoException | CodecConfigurationException | IllegalStateException | IllegalArgumentException
                 | ClassCastException e) {
            String message = String.format(Constants.ERROR_STORAGE, operation, collectionName);
            log.error("execute[0]: " + message + ": " + e.getMessage());
            throw new DataSourceException(message, e);
        }
    }
}