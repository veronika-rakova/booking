package ru.sfedu.booking.utils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

public class JsonTextTest {

    @Test
    public void testToJsonAndBack() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("name", "Синяя");
        source.put("capacity", 10);
        source.put("slots", List.of(Map.of("day", "MONDAY")));
        String json = JsonConverter.toJson(source);
        Assert.assertTrue(json.contains("\"name\":\"Синяя\""));
        Assert.assertEquals(source, JsonConverter.fromJson(json));
    }

    @Test(expected = ClassCastException.class)
    public void testFromWrongJson() {
        JsonConverter.fromJson("{name");
    }

    @Test(expected = ClassCastException.class)
    public void testToJsonWithCycle() {
        Map<String, Object> cycle = new LinkedHashMap<>();
        cycle.put("self", cycle);
        JsonConverter.toJson(cycle);
    }
}