package ru.sfedu.booking.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.LongFunction;
import java.util.function.Predicate;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.utils.JsonConverter;

public class EntitySettings<T, ID> {

    public record Reference<T>(String field, String storedField, Class<?> target, Function<T, Long> idGetter,
                               BiConsumer<T, Long> idSetter, boolean required, boolean owned) {
    }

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

    public Optional<String> findViolation(T entity) {
        for (Map.Entry<String, Predicate<T>> rule : rules.entrySet()) {
            if (!rule.getValue().test(entity)) {
                return Optional.of(rule.getKey());
            }
        }
        return Optional.empty();
    }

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

    public T fromMap(Map<String, Object> map, ID id) {
        T entity = JsonConverter.mapToObject(map, type);
        setId(entity, id);
        linkReferences(entity, map);
        return entity;
    }

    public Map<String, Object> toRow(T entity) {
        Map<String, Object> row = new LinkedHashMap<>();
        ID id = getId(entity);
        row.put(Constants.FIELD_ID, id instanceof UUID ? id.toString() : id);
        row.putAll(toMap(entity));
        if (row.get(Constants.HISTORY_FIELD_OBJECT) instanceof Map<?, ?> object) {
            row.put(Constants.HISTORY_FIELD_OBJECT, JsonConverter.toJson(object));
        }
        return row;
    }

    public T fromRow(Map<String, Object> row) {
        Map<String, Object> values = new LinkedHashMap<>(row);
        values.values().removeIf(Objects::isNull);
        if (values.get(Constants.HISTORY_FIELD_OBJECT) instanceof String json) {
            values.put(Constants.HISTORY_FIELD_OBJECT, JsonConverter.fromJson(json));
        }
        T entity = JsonConverter.mapToObject(values, type);
        linkReferences(entity, values);
        return entity;
    }

    private void linkReferences(T entity, Map<String, Object> values) {
        for (Reference<T> reference : references) {
            Object storedId = values.get(reference.storedField());
            if (storedId != null) {
                reference.idSetter().accept(entity, Long.valueOf(String.valueOf(storedId)));
            }
        }
    }
}