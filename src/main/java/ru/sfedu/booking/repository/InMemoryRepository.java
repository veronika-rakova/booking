package ru.sfedu.booking.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;

/**
 * Временное хранилище в памяти. Используется, когда MongoDB недоступна, и в тестах.
 * Хранит данные в том же виде, что и MongoDB: связи записаны как id.
 *
 * @param <T>  класс сущности
 * @param <ID> тип идентификатора
 */
public class InMemoryRepository<T, ID extends Comparable<ID>> implements MongoRepository<T, ID> {

    private static final Logger log = Logger.getLogger(InMemoryRepository.class);

    /** Записи одной коллекции. Коллекцию users делят между собой репозитории Client, Admin и User. */
    public static class Records {
        private final Map<Object, Map<String, Object>> byId = new TreeMap<>();
        private long lastNumber;
    }

    private final EntitySettings<T, ID> settings;
    private final Records records;

    public InMemoryRepository(EntitySettings<T, ID> settings, Records records) {
        this.settings = settings;
        this.records = records;
    }

    @Override
    public boolean create(T entity) {
        if (entity == null) {
            log.error("create[0]: entity is null, collection = " + settings.getCollection());
            return false;
        }
        if (settings.getId(entity) == null) {
            settings.setId(entity, settings.newId(records.lastNumber + 1));
        }
        ID id = settings.getId(entity);
        if (records.byId.containsKey(id)) {
            log.warn("create[1]: id " + id + " already exists in " + settings.getCollection());
            return false;
        }
        records.byId.put(id, settings.toMap(entity));
        if (id instanceof Long number) {
            records.lastNumber = Math.max(records.lastNumber, number);
        }
        log.info("create[2]: created in " + settings.getCollection() + ", id = " + id);
        return true;
    }

    @Override
    public Optional<T> findById(ID id) {
        if (!exists(id)) {
            log.warn("findById[0]: id " + id + " not found in " + settings.getCollection());
            return Optional.empty();
        }
        return Optional.of(settings.fromMap(records.byId.get(id), id));
    }

    @Override
    public List<T> findAll() {
        List<T> result = new ArrayList<>();
        for (ID id : ids()) {
            result.add(settings.fromMap(records.byId.get(id), id));
        }
        return result;
    }

    @Override
    public List<T> findByField(String field, Object value) {
        List<T> result = new ArrayList<>();
        for (ID id : ids()) {
            Map<String, Object> record = records.byId.get(id);
            if (value != null && value.equals(record.get(field))) {
                result.add(settings.fromMap(record, id));
            }
        }
        return result;
    }

    @Override
    public boolean update(T entity) {
        if (entity == null || !exists(settings.getId(entity))) {
            log.warn("update[0]: entity is null or not found in " + settings.getCollection());
            return false;
        }
        records.byId.put(settings.getId(entity), settings.toMap(entity));
        log.info("update[1]: updated in " + settings.getCollection() + ", id = " + settings.getId(entity));
        return true;
    }

    @Override
    public boolean deleteById(ID id) {
        if (!exists(id)) {
            log.warn("deleteById[0]: id " + id + " not found in " + settings.getCollection());
            return false;
        }
        records.byId.remove(id);
        log.info("deleteById[1]: deleted from " + settings.getCollection() + ", id = " + id);
        return true;
    }

    @Override
    public long count() {
        return ids().size();
    }

    @SuppressWarnings("unchecked")
    private List<ID> ids() {
        List<ID> result = new ArrayList<>();
        for (Object id : records.byId.keySet()) {
            if (exists((ID) id)) {
                result.add((ID) id);
            }
        }
        return result;
    }

    private boolean exists(ID id) {
        Map<String, Object> record = id == null ? null : records.byId.get(id);
        if (record == null) {
            return false;
        }
        Optional<String> userType = settings.getUserType();
        return userType.isEmpty() || userType.get().equals(record.get(Constants.JSON_USER_TYPE_PROPERTY));
    }
}