package ru.sfedu.booking.model.history;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import ru.sfedu.booking.Constants;

public class HistoryContent {

    private UUID id;
    private String className;
    private LocalDateTime createdDate;
    private String actor;
    private String methodName;
    private Map<String, Object> object;
    private HistoryStatus status;

    public HistoryContent() {
        this.id = UUID.randomUUID();
        this.createdDate = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        this.actor = Constants.DEFAULT_ACTOR;
        this.object = new LinkedHashMap<>();
        this.status = HistoryStatus.SUCCESS;
    }

    public HistoryContent(String className, String methodName, Map<String, Object> object, HistoryStatus status) {
        this();
        this.className = className;
        this.methodName = methodName;
        this.object = object;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public String getActor() {
        return actor;
    }

    public void setActor(String actor) {
        this.actor = actor;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public Map<String, Object> getObject() {
        return object;
    }

    public void setObject(Map<String, Object> object) {
        this.object = object;
    }

    public HistoryStatus getStatus() {
        return status;
    }

    public void setStatus(HistoryStatus status) {
        this.status = status;
    }
}