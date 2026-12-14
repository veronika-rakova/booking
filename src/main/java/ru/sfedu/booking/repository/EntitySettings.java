package ru.sfedu.booking.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.LongFunction;
import java.util.function.Predicate;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.utils.JsonConverter;

/**
 * Настройки одной сущности для общего CRUD-механизма: имя коллекции, работа с id,
 * ссылки на другие сущности, уникальные поля и правила проверки.
 *
 * @param <T>  класс сущности
 * @param <ID> тип идентификатора
 */
public class EntitySettings<T, ID> {

    /**
     * Ссылка на другую сущность. В хранилище вместо вложенного объекта лежит только его id.
     *
     * @param field       поле объекта, например client
     * @param storedField поле в хранилище, например clientId
     * @param target      класс, на который указывает ссылка
     * @param idGetter    как получить id связанного объекта
     * @param idSetter    как после чтения положить в объект «заготовку» с этим id
     * @param required    обязательна ли ссылка
     * @param owned       true, если запись — часть владельца и удаляется вместе с ним
     */
    public record Reference<T>(String field, String storedField, Class<?> target, Function<T, Long> idGetter,
                               BiConsumer<T, Long> idSetter, boolean required, boolean owned) {
    }

    /**
     * Поле, значение которого не должно повторяться.
     *
     * @param storedField поле в хранилище
     * @param getter      как получить значение поля
     */
    public record UniqueField<T>(String storedField, Function<T, Object> getter) {
    }

    private final Class<T> type;
    private final String collection;
    private final Function<T, ID> idGetter;
    private final BiConsumer<T, ID> idSetter;
    private final LongFunction<ID> idFactory;
    private final List<Reference<T>> references = new ArrayList<>();
    private final List<UniqueField<T>> uniqueFields = new ArrayList<>();
    private final List<String> derivedFields = new ArrayList<>();
    private final Map<String, Predicate<T>> rules = new LinkedHashMap<>();
    private String userType;

    public EntitySettings(Class<T> type, String collection, Function<T, ID> idGetter, BiConsumer<T, ID> idSetter,
                          LongFunction<ID> idFactory) {
        this.type = type;
        this.collection = collection;
        this.idGetter = idGetter;
        this.idSetter = idSetter;
        this.idFactory = idFactory;
    }

    EntitySettings<T, ID> reference(Reference<T> reference) {
        references.add(reference);
        return this;
    }

    EntitySettings<T, ID> unique(String storedField, Function<T, Object> getter) {
        uniqueFields.add(new UniqueField<>(storedField, getter));
        return this;
    }

    EntitySettings<T, ID> derived(String... fields) {
        derivedFields.addAll(List.of(fields));
        return this;
    }

    EntitySettings<T, ID> rule(String description, Predicate<T> condition) {
        rules.put(description, condition);
        return this;
    }

    EntitySettings<T, ID> onlyUserType(String value) {
        this.userType = value;
        return this;
    }

    public Class<T> getType() {
        return type;
    }

    public String getCollection() {
        return collection;
    }

    public List<Reference<T>> getReferences() {
        return references;
    }

    public List<UniqueField<T>> getUniqueFields() {
        return uniqueFields;
    }

    public Optional<String> getUserType() {
        return Optional.ofNullable(userType);
    }

    public ID getId(T entity) {
        return idGetter.apply(entity);
    }

    public void setId(T entity, ID id) {
        idSetter.accept(entity, id);
    }

    public ID newId(long number) {
        return idFactory.apply(number);
    }

    /**
     * Проверяет правила сущности.
     *
     * @param entity проверяемый объект
     * @return текст первого нарушенного правила или пустой Optional, если всё верно
     */
    public Optional<String> findViolation(T entity) {
        for (Map.Entry<String, Predicate<T>> rule : rules.entrySet()) {
            if (!rule.getValue().test(entity)) {
                return Optional.of(rule.getKey());
            }
        }
        return Optional.empty();
    }

    /**
     * Превращает объект в набор «поле — значение» для хранилища: связанные объекты заменяются их id.
     *
     * @param entity сохраняемый объект
     * @return значения полей без id самой записи
     */
    public Map<String, Object> toMap(T entity) {
        Map<String, Object> map = JsonConverter.objectToMap(entity);
        map.remove(Constants.FIELD_ID);
        derivedFields.forEach(map::remove);
        for (Reference<T> reference : references) {
            map.remove(reference.field());
            map.put(reference.storedField(), reference.idGetter().apply(entity));
        }
        return map;
    }

    /**
     * Восстанавливает объект из хранилища. Вместо связанных объектов пока стоят заготовки с id,
     * полными объектами их заменяет EntityGraph.
     *
     * @param map значения полей
     * @param id  идентификатор записи
     * @return восстановленный объект
     */
    public T fromMap(Map<String, Object> map, ID id) {
        T entity = JsonConverter.mapToObject(map, type);
        setId(entity, id);
        for (Reference<T> reference : references) {
            if (map.get(reference.storedField()) instanceof Number storedId) {
                reference.idSetter().accept(entity, storedId.longValue());
            }
        }
        return entity;
    }
}