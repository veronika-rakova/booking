package ru.sfedu.booking.repository;

import java.util.Map;

import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;

final class TestHistory {

    private TestHistory() {
    }

    static HistoryContent newContent(String methodName) {
        return new HistoryContent("Room", methodName, Map.of("name", "Синяя; \"тихая\""), HistoryStatus.SUCCESS);
    }
}