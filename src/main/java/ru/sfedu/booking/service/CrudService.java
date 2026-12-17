package ru.sfedu.booking.service;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.repository.DataStorage;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntityGraph;
import ru.sfedu.booking.repository.EntityLoader;
import ru.sfedu.booking.repository.EntityRepository;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.repository.EntitySettings.Reference;
import ru.sfedu.booking.repository.EntitySettings.UniqueField;

/**
 * CRUD одной сущности с проверками: правильность полей, уникальность, существование связанных записей,
 * запрет удалять то, на что ссылаются другие. Общий для всех сущностей.
 * Пустой результат значит «данных нет» или «правила не разрешают».
 * Сбой хранилища или истории — это всегда DataSourceException, изменения при этом отменяются.
 *
 * @param <T>  класс сущности
 * @param <ID> тип идентификатора
 */
public class CrudService<T, ID> {

    private static final Logger log = Logger.getLogger(CrudService.class);

    private final DataStorage storage;
    private final EntitySettings<T, ID> settings;
    private final EntityRepository<T, ID> repository;
    private final AuditedExecutor executor;
    private final String name;

    /**
     * @param storage    хранилище
     * @param settings   настройки сущности
     * @param repository репозиторий сущности
     * @param executor   выполняет операцию одной транзакцией вместе с записью в историю
     */
    public CrudService(DataStorage storage, EntitySettings<T, ID> settings, EntityRepository<T, ID> repository,
                       AuditedExecutor executor) {
        this.storage = storage;
        this.settings = settings;
        this.repository = repository;
        this.executor = executor;
        this.name = settings.getType().getSimpleName();
    }

    /**
     * Create: сохраняет новую сущность.
     *
     * @param entity новый объект; если id не задан, он будет присвоен
     * @return сохранённый объект или пустой Optional при отказе
     */
    public Optional<T> create(T entity) {
        return execute("create", entity, () -> insert(entity));
    }

    /**
     * Read: читает сущность по id вместе со связанными объектами.
     *
     * @param id идентификатор
     * @return найденный объект или пустой Optional
     */
    public Optional<T> findById(ID id) {
        if (id == null) {
            log.error("findById[0]: " + name + " id is null");
            return Optional.empty();
        }
        Optional<T> result = storage.inTransaction(() -> isHistory() ? repository.findById(id)
                : new EntityLoader(storage).find(settings.getType(), (Long) id));
        log.debug("findById[1]: " + name + " id = " + id + ", found = " + result.isPresent());
        return result;
    }

    /**
     * Read: читает все сущности вместе со связанными объектами.
     *
     * @return список объектов, пустой, если записей нет
     * @throws DataSourceException если хранилище недоступно
     */
    public List<T> findAll() {
        List<T> result = storage.inTransaction(() -> isHistory() ? repository.findAll()
                : new EntityGraph(storage).all(settings.getType()));
        log.debug("findAll[0]: " + name + " count = " + result.size());
        return result;
    }

    /**
     * Read: ищет сущности по значению поля. Связанные объекты содержат только id.
     *
     * @param field имя поля в хранилище, например email или roomId
     * @param value искомое значение
     * @return список найденных объектов, пустой, если подходящих нет
     * @throws DataSourceException если хранилище недоступно
     */
    public List<T> findByField(String field, Object value) {
        return storage.inTransaction(() -> repository.findByField(field, value));
    }

    /**
     * Update: заменяет сущность с тем же id.
     *
     * @param entity объект с новыми значениями
     * @return сохранённый объект или пустой Optional при отказе
     */
    public Optional<T> update(T entity) {
        return execute("update", entity, () -> modify(entity));
    }

    /**
     * Delete: удаляет сущность, если на неё никто не ссылается.
     * Вместе с ней удаляются зависимые записи. Если любой шаг не удался, остаётся всё.
     *
     * @param id идентификатор
     * @return true — удалено, false — не найдено или удалять нельзя
     * @throws DataSourceException при сбое, данные остаются прежними
     */
    public boolean delete(ID id) {
        T existing = findById(id).orElse(null);
        return execute("delete", existing, () -> {
            Optional<T> found = findById(id);
            return remove(id) ? found : Optional.empty();
        }).isPresent();
    }

    Optional<T> insert(T entity) {
        if (!isCorrect(entity) || !repository.create(entity)) {
            log.warn("insert[0]: " + name + " is rejected");
            return Optional.empty();
        }
        log.info("insert[1]: " + name + " created, id = " + settings.getId(entity));
        return Optional.of(entity);
    }

    Optional<T> modify(T entity) {
        if (!isCorrect(entity) || !repository.update(entity)) {
            log.warn("modify[0]: " + name + " is rejected");
            return Optional.empty();
        }
        log.info("modify[1]: " + name + " updated, id = " + settings.getId(entity));
        return Optional.of(entity);
    }

    boolean remove(ID id) {
        if (id == null || repository.findById(id).isEmpty()) {
            log.warn("remove[0]: " + name + " with id " + id + " not found");
            return false;
        }
        if (isUsed(id)) {
            return false;
        }
        EntityCatalog.LINKED.forEach(other -> removeOwned(other, id));
        if (!repository.deleteById(id)) {
            throw new DataSourceException(String.format(Constants.ERROR_STORAGE, "remove", name));
        }
        log.info("remove[1]: " + name + " id = " + id + " is deleted");
        return true;
    }

    private boolean isHistory() {
        return settings.getType() == HistoryContent.class;
    }

    private Optional<T> execute(String operation, T entity, Supplier<Optional<T>> action) {
        return isHistory() ? storage.inTransaction(action)
                : executor.execute(operation, settings.getType(), entity, action);
    }

    private boolean isCorrect(T entity) {
        if (entity == null) {
            log.error("isCorrect[0]: " + name + " is null");
            return false;
        }
        Optional<String> violation = settings.findViolation(entity);
        if (violation.isPresent()) {
            log.error("isCorrect[1]: " + name + ": " + violation.get());
            return false;
        }
        return hasExistingReferences(entity) && hasUniqueFields(entity);
    }

    private boolean hasExistingReferences(T entity) {
        for (Reference<T> reference : settings.getReferences()) {
            Long id = reference.idGetter().apply(entity);
            if (id == null && !reference.required()) {
                continue;
            }
            if (id == null || storage.repository(reference.target()).findById(id).isEmpty()) {
                log.error("hasExistingReferences[0]: " + name + ": " + reference.storedField() + " = " + id
                        + " points to nothing");
                return false;
            }
        }
        return true;
    }

    private boolean hasUniqueFields(T entity) {
        for (UniqueField<T> field : settings.getUniqueFields()) {
            Object value = field.getter().apply(entity);
            for (EntitySettings<?, Long> other : EntityCatalog.LINKED) {
                if (other.getCollection().equals(settings.getCollection())
                        && isTaken(other, field.storedField(), value, settings.getId(entity))) {
                    log.warn("hasUniqueFields[0]: " + name + ": " + field.storedField() + " = " + value + " is already used");
                    return false;
                }
            }
        }
        return true;
    }

    private <E> boolean isTaken(EntitySettings<E, Long> other, String field, Object value, ID ownId) {
        for (E found : storage.repository(other.getType()).findAll()) {
            Object stored = other.toMap(found).get(field);
            if (stored != null && isSameValue(stored, value) && !other.getId(found).equals(ownId)) {
                return true;
            }
        }
        return false;
    }

    private boolean isSameValue(Object first, Object second) {
        return String.valueOf(first).trim().equalsIgnoreCase(String.valueOf(second).trim());
    }

    private boolean isUsed(ID id) {
        for (EntitySettings<?, Long> other : EntityCatalog.LINKED) {
            for (Reference<?> reference : other.getReferences()) {
                if (pointsHere(reference) && !reference.owned()
                        && !storage.repository(other.getType()).findByField(reference.storedField(), id).isEmpty()) {
                    log.warn("isUsed[0]: " + name + " id = " + id + " is used by " + other.getType().getSimpleName()
                            + ", it cannot be deleted");
                    return true;
                }
            }
        }
        return false;
    }

    private <E> void removeOwned(EntitySettings<E, Long> other, ID id) {
        for (Reference<E> reference : other.getReferences()) {
            if (pointsHere(reference) && reference.owned()) {
                EntityRepository<E, Long> owned = storage.repository(other.getType());
                owned.findByField(reference.storedField(), id).forEach(entity -> owned.deleteById(other.getId(entity)));
            }
        }
    }

    private boolean pointsHere(Reference<?> reference) {
        return reference.target().isAssignableFrom(settings.getType());
    }
}