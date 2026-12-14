package ru.sfedu.booking.repository;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mongodb.client.MongoDatabase;

import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.users.User;

/**
 * Набор репозиториев всех сущностей: либо поверх MongoDB, либо в памяти.
 */
public final class DataStorage {

    private final Map<Class<?>, MongoRepository<?, Long>> repositories = new HashMap<>();
    private final MongoRepository<HistoryContent, UUID> history;

    private DataStorage(MongoRepository<HistoryContent, UUID> history) {
        this.history = history;
    }

    /**
     * Создаёт хранилище поверх MongoDB.
     *
     * @param database          база данных
     * @param historyCollection имя коллекции с историей изменений
     * @return готовое хранилище
     */
    public static DataStorage mongo(MongoDatabase database, String historyCollection) {
        DataStorage storage = new DataStorage(new MongoHistoryRepository(database, historyCollection));
        EntityCatalog.LINKED.forEach(settings -> storage.addMongo(database, settings));
        storage.addMongo(database, EntityCatalog.CLIENT);
        storage.addMongo(database, EntityCatalog.ADMIN);
        return storage;
    }

    /**
     * Создаёт временное хранилище в памяти: данные живут, пока работает программа.
     *
     * @return готовое хранилище
     */
    public static DataStorage inMemory() {
        DataStorage storage = new DataStorage(
                new InMemoryRepository<>(EntityCatalog.HISTORY, new InMemoryRepository.Records()));
        for (EntitySettings<?, Long> settings : EntityCatalog.LINKED) {
            InMemoryRepository.Records records = new InMemoryRepository.Records();
            storage.addInMemory(settings, records);
            if (settings.getType() == User.class) {
                storage.addInMemory(EntityCatalog.CLIENT, records);
                storage.addInMemory(EntityCatalog.ADMIN, records);
            }
        }
        return storage;
    }

    private <T> void addMongo(MongoDatabase database, EntitySettings<T, Long> settings) {
        repositories.put(settings.getType(), new MongoEntityRepository<>(database, settings.getCollection(), settings));
    }

    private <T> void addInMemory(EntitySettings<T, Long> settings, InMemoryRepository.Records records) {
        repositories.put(settings.getType(), new InMemoryRepository<>(settings, records));
    }

    /**
     * Возвращает репозиторий сущности.
     *
     * @param type класс сущности, например Room.class
     * @param <T>  класс сущности
     * @return репозиторий этой сущности
     */
    @SuppressWarnings("unchecked")
    public <T> MongoRepository<T, Long> repository(Class<T> type) {
        return (MongoRepository<T, Long>) repositories.get(type);
    }

    public MongoRepository<HistoryContent, UUID> history() {
        return history;
    }
}