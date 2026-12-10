package ru.sfedu.booking.dataprovider.xml;

import org.simpleframework.xml.Element;
import org.simpleframework.xml.Root;

import ru.sfedu.booking.Constants;

@Root(name = Constants.XML_ROOM_ELEMENT)
public class RoomXml {

    @Element(name = Constants.ROOM_FIELD_ID, required = false)
    private String id;

    @Element(name = Constants.ROOM_FIELD_NAME, required = false)
    private String name;

    @Element(name = Constants.ROOM_FIELD_DESCRIPTION, required = false)
    private String description;

    @Element(name = Constants.ROOM_FIELD_CAPACITY, required = false)
    private String capacity;

    @Element(name = Constants.ROOM_FIELD_FLOOR, required = false)
    private String floor;

    @Element(name = Constants.ROOM_FIELD_BUILDING, required = false)
    private String building;

    @Element(name = Constants.ROOM_FIELD_HOURLY_RATE, required = false)
    private String hourlyRate;

    @Element(name = Constants.ROOM_FIELD_STATUS, required = false)
    private String status;

    @Element(name = Constants.ROOM_FIELD_AREA_SQM, required = false)
    private String areaSqm;

    @Element(name = Constants.ROOM_FIELD_HAS_PROJECTOR, required = false)
    private String hasProjector;

    @Element(name = Constants.ROOM_FIELD_HAS_WHITEBOARD, required = false)
    private String hasWhiteboard;

    @Element(name = Constants.ROOM_FIELD_CREATED_AT, required = false)
    private String createdAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCapacity() {
        return capacity;
    }

    public void setCapacity(String capacity) {
        this.capacity = capacity;
    }

    public String getFloor() {
        return floor;
    }

    public void setFloor(String floor) {
        this.floor = floor;
    }

    public String getBuilding() {
        return building;
    }

    public void setBuilding(String building) {
        this.building = building;
    }

    public String getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(String hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAreaSqm() {
        return areaSqm;
    }

    public void setAreaSqm(String areaSqm) {
        this.areaSqm = areaSqm;
    }

    public String getHasProjector() {
        return hasProjector;
    }

    public void setHasProjector(String hasProjector) {
        this.hasProjector = hasProjector;
    }

    public String getHasWhiteboard() {
        return hasWhiteboard;
    }

    public void setHasWhiteboard(String hasWhiteboard) {
        this.hasWhiteboard = hasWhiteboard;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}