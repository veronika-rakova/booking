package ru.sfedu.booking.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import ru.sfedu.booking.Constants;

public class RecordStore {

    private List<Map<String, Object>> rows = new ArrayList<>();
    private long lastNumber;

    protected List<Map<String, Object>> load() {
        return new ArrayList<>(rows);
    }

    protected void save(List<Map<String, Object>> newRows) {
        rows = newRows;
    }

    long nextNumber(List<Map<String, Object>> existing) {
        for (Map<String, Object> row : existing) {
            lastNumber = Math.max(lastNumber, Long.parseLong(String.valueOf(row.get(Constants.FIELD_ID))));
        }
        lastNumber++;
        return lastNumber;
    }
}