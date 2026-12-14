package ru.sfedu.booking.utils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.type.CollectionType;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

public final class JsonConverter {

    private static final Logger log = Logger.getLogger(JsonConverter.class);

    private static final ObjectMapper MAPPER = createObjectMapper();

    private static final TypeReference<LinkedHashMap<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private JsonConverter() {
    }

    public static ObjectMapper createObjectMapper() {
        log.debug("createObjectMapper[0]: start");
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.WRITE_ENUMS_USING_INDEX);
        mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        mapper.configOverride(BigDecimal.class).setFormat(JsonFormat.Value.forShape(JsonFormat.Shape.STRING));
        mapper.configOverride(UUID.class).setFormat(JsonFormat.Value.forShape(JsonFormat.Shape.STRING));
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.NONE);
        mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        JsonMixIns.register(mapper);
        log.debug("createObjectMapper[1]: mapper configured");
        return mapper;
    }

    public static <T> List<T> jsonArrayToObjectList(List<Map<String, Object>> map, Class<T> tClass) {
        log.debug("jsonArrayToObjectList[0]: start, class = " + tClass.getSimpleName()
                + ", size = " + (map == null ? null : map.size()));
        try {
            CollectionType listType = MAPPER.getTypeFactory().constructCollectionType(ArrayList.class, tClass);
            List<T> objects = MAPPER.convertValue(map, listType);
            log.debug("jsonArrayToObjectList[1]: converted objects = " + (objects == null ? null : objects.size()));
            return objects;
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new ClassCastException(ex.getMessage());
        }
    }

    public static Map<String, Object> objectToMap(Object object) {
        log.debug("objectToMap[0]: start, class = " + (object == null ? null : object.getClass().getSimpleName()));
        if (object == null) {
            log.warn("objectToMap[1]: object is null, empty map returned");
            return new LinkedHashMap<>();
        }
        try {
            Map<String, Object> result = MAPPER.convertValue(object, MAP_TYPE);
            log.debug("objectToMap[2]: result keys = " + result.keySet());
            return result;
        } catch (Exception ex) {
            log.error("objectToMap[3]: " + ex.getMessage());
            throw new ClassCastException(ex.getMessage());
        }
    }

    public static <T> List<Map<String, Object>> objectListToJsonArray(List<T> objects) {
        log.debug("objectListToJsonArray[0]: start, size = " + (objects == null ? null : objects.size()));
        if (objects == null) {
            log.warn("objectListToJsonArray[1]: list is null, empty list returned");
            return new ArrayList<>();
        }
        List<Map<String, Object>> result = objects.stream()
                .map(JsonConverter::objectToMap)
                .collect(Collectors.toList());
        log.debug("objectListToJsonArray[2]: converted maps = " + result.size());
        return result;
    }

    public static <T> T mapToObject(Map<String, Object> map, Class<T> tClass) {
        log.debug("mapToObject[0]: start, class = " + tClass.getSimpleName());
        try {
            T result = MAPPER.convertValue(map, tClass);
            log.debug("mapToObject[1]: object created");
            return result;
        } catch (Exception ex) {
            log.error("mapToObject[2]: " + ex.getMessage());
            throw new ClassCastException(ex.getMessage());
        }
    }

    public static String toJson(Object object) {
        try {
            return MAPPER.writeValueAsString(object);
        } catch (JsonProcessingException ex) {
            log.error("toJson[0]: " + ex.getMessage());
            throw new ClassCastException(ex.getMessage());
        }
    }

    public static Map<String, Object> fromJson(String json) {
        try {
            return MAPPER.readValue(json, MAP_TYPE);
        } catch (JsonProcessingException ex) {
            log.error("fromJson[0]: " + ex.getMessage());
            throw new ClassCastException(ex.getMessage());
        }
    }
}