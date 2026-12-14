package ru.sfedu.booking.repository;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import com.mongodb.client.MongoDatabase;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.model.history.HistoryContent;

public final class DataStorage {

    private static final List<EntitySettings<?, Long>> ENTITIES = allEntities();

    private final Map<Class<?>, EntityRepository<?, Long>> repositories = new HashMap<>();
    private EntityRepository<HistoryContent, UUID> history;

    private DataStorage(EntityRepository<HistoryContent, UUID> history) {
        this.history = history;
    }

    private static List<EntitySettings<?, Long>> allEntities() {
        List<EntitySettings<?, Long>> result = new ArrayList<>(EntityCatalog.LINKED);
        result.add(EntityCatalog.CLIENT);
        result.add(EntityCatalog.ADMIN);
        return result;
    }

    public static DataStorage mongo(MongoDatabase database, String historyCollection) {
        DataStorage storage = new DataStorage(new MongoHistoryRepository(database, historyCollection));
        ENTITIES.forEach(settings -> storage.addMongo(database, settings));
        return storage;
    }

    public static DataStorage jdbc(JdbcConnection connection) {
        DataStorage storage = new DataStorage(new JdbcEntityRepository<>(connection, EntityCatalog.HISTORY));
        ENTITIES.forEach(settings -> storage.addJdbc(connection, settings));
        return storage;
    }

    public static DataStorage inMemory() {
        return records(name -> new RecordStore());
    }

    public static DataStorage csv(Path directory) {
        return records(name -> new CsvRecordStore(directory.resolve(name + Constants.CSV_EXTENSION)));
    }

    public static DataStorage xml(Path directory) {
        return records(name -> new XmlRecordStore(directory.resolve(name + Constants.XML_EXTENSION)));
    }

    private static DataStorage records(Function<String, RecordStore> storeFactory) {
        DataStorage storage = new DataStorage(new RecordRepository<>(
                storeFactory.apply(Constants.COLLECTION_HISTORY), EntityCatalog.HISTORY));
        Map<String, RecordStore> stores = new HashMap<>();
        for (EntitySettings<?, Long> settings : ENTITIES) {
            storage.addRecords(stores.computeIfAbsent(settings.getCollection(), storeFactory), settings);
        }
        return storage;
    }

    private <T> void addMongo(MongoDatabase database, EntitySettings<T, Long> settings) {
        repositories.put(settings.getType(), new MongoEntityRepository<>(database, settings.getCollection(), settings));
    }

    private <T> void addJdbc(JdbcConnection connection, EntitySettings<T, Long> settings) {
        repositories.put(settings.getType(), new JdbcEntityRepository<>(connection, settings));
    }

    private <T> void addRecords(RecordStore store, EntitySettings<T, Long> settings) {
        repositories.put(settings.getType(), new RecordRepository<>(store, settings));
    }

    @SuppressWarnings("unchecked")
    public <T> EntityRepository<T, Long> repository(Class<T> type) {
        return (EntityRepository<T, Long>) repositories.get(type);
    }

    public EntityRepository<HistoryContent, UUID> history() {
        return history;
    }

    void keepHistoryIn(EntityRepository<HistoryContent, UUID> repository) {
        this.history = repository;
    }
}