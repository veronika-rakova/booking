package ru.sfedu.booking.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;

public class RecordRepository<T, ID> implements EntityRepository<T, ID> {

    private static final Logger log = Logger.getLogger(RecordRepository.class);

    private static final int NOT_FOUND = -1;

    private final RecordStore store;
    private final EntitySettings<T, ID> settings;
    private final RollbackJournal journal;
    private final String name;

    public RecordRepository(RecordStore store, EntitySettings<T, ID> settings, RollbackJournal journal) {
        this.store = store;
        this.settings = settings;
        this.journal = journal;
        this.name = settings.getCollection();
    }

    @Override
    public boolean create(T entity) {
        if (entity == null) {
            log.error("create[0]: entity is null, storage = " + name);
            return false;
        }
        List<Map<String, Object>> rows = store.load();
        if (settings.getId(entity) == null) {
            settings.setId(entity, newId(rows));
        }
        ID id = settings.getId(entity);
        if (rows.stream().anyMatch(row -> hasValue(row, Constants.FIELD_ID, id))) {
            log.warn("create[1]: id " + id + " already exists in " + name);
            return false;
        }
        rows.add(settings.toRow(entity));
        save(rows);
        log.info("create[2]: created in " + name + ", id = " + id);
        return true;
    }

    private void save(List<Map<String, Object>> rows) {
        if (journal.isActive()) {
            List<Map<String, Object>> previous = store.load();
            journal.onRollback(() -> store.save(previous));
        }
        store.save(rows);
    }

    private ID newId(List<Map<String, Object>> rows) {
        try {
            return settings.newId(settings == EntityCatalog.HISTORY ? 0 : store.nextNumber(rows));
        } catch (NumberFormatException e) {
            throw failure("newId", e);
        }
    }

    @Override
    public Optional<T> findById(ID id) {
        List<T> found = findByField(Constants.FIELD_ID, id);
        if (found.isEmpty()) {
            log.warn("findById[0]: id " + id + " not found in " + name);
            return Optional.empty();
        }
        return Optional.of(found.get(0));
    }

    @Override
    public List<T> findAll() {
        List<T> result = new ArrayList<>();
        for (Map<String, Object> row : store.load()) {
            if (isOwn(row)) {
                result.add(toEntity(row));
            }
        }
        log.debug("findAll[0]: storage = " + name + ", found = " + result.size());
        return result;
    }

    @Override
    public List<T> findByField(String field, Object value) {
        List<T> result = new ArrayList<>();
        for (Map<String, Object> row : store.load()) {
            if (isOwn(row) && hasValue(row, field, value)) {
                result.add(toEntity(row));
            }
        }
        log.debug("findByField[0]: storage = " + name + ", field = " + field + ", found = " + result.size());
        return result;
    }

    @Override
    public boolean update(T entity) {
        List<Map<String, Object>> rows = store.load();
        int index = entity == null ? NOT_FOUND : indexOf(rows, settings.getId(entity));
        if (index == NOT_FOUND) {
            log.warn("update[0]: entity is null or not found in " + name);
            return false;
        }
        rows.set(index, settings.toRow(entity));
        save(rows);
        log.info("update[1]: updated in " + name + ", id = " + settings.getId(entity));
        return true;
    }

    @Override
    public boolean deleteById(ID id) {
        List<Map<String, Object>> rows = store.load();
        int index = indexOf(rows, id);
        if (index == NOT_FOUND) {
            log.warn("deleteById[0]: id " + id + " not found in " + name);
            return false;
        }
        rows.remove(index);
        save(rows);
        log.info("deleteById[1]: deleted from " + name + ", id = " + id);
        return true;
    }

    @Override
    public long count() {
        return store.load().stream().filter(this::isOwn).count();
    }

    private int indexOf(List<Map<String, Object>> rows, ID id) {
        for (int i = 0; i < rows.size(); i++) {
            if (isOwn(rows.get(i)) && hasValue(rows.get(i), Constants.FIELD_ID, id)) {
                return i;
            }
        }
        return NOT_FOUND;
    }

    private boolean hasValue(Map<String, Object> row, String field, Object value) {
        Object stored = row.get(field);
        return stored != null && value != null && String.valueOf(stored).equals(String.valueOf(value));
    }

    private boolean isOwn(Map<String, Object> row) {
        Optional<String> userType = settings.getUserType();
        return userType.isEmpty() || hasValue(row, Constants.JSON_USER_TYPE_PROPERTY, userType.get());
    }

    private T toEntity(Map<String, Object> row) {
        try {
            T entity = settings.fromRow(row);
            if (settings.getId(entity) == null) {
                throw new NumberFormatException("id is missing");
            }
            return entity;
        } catch (ClassCastException | NumberFormatException e) {
            throw failure("toEntity", e);
        }
    }

    private DataSourceException failure(String operation, RuntimeException cause) {
        String message = String.format(Constants.ERROR_STORAGE, operation, name);
        log.error("failure[0]: " + message + ": " + cause.getMessage());
        return new DataSourceException(message, cause);
    }
}