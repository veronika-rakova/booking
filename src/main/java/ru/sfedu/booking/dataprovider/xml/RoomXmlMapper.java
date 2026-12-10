package ru.sfedu.booking.dataprovider.xml;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.dataprovider.RoomFields;
import ru.sfedu.booking.model.rooms.Room;

public final class RoomXmlMapper {

    private RoomXmlMapper() {
    }

    public static RoomXml toXml(Room room) {
        RoomXml xml = new RoomXml();
        xml.setId(RoomFields.format(room.getId()));
        xml.setName(RoomFields.format(room.getName()));
        xml.setDescription(RoomFields.format(room.getDescription()));
        xml.setCapacity(RoomFields.format(room.getCapacity()));
        xml.setFloor(RoomFields.format(room.getFloor()));
        xml.setBuilding(RoomFields.format(room.getBuilding()));
        xml.setHourlyRate(RoomFields.format(room.getHourlyRate()));
        xml.setStatus(RoomFields.format(room.getStatus()));
        xml.setAreaSqm(RoomFields.format(room.getAreaSqm()));
        xml.setHasProjector(RoomFields.format(room.hasProjector()));
        xml.setHasWhiteboard(RoomFields.format(room.hasWhiteboard()));
        xml.setCreatedAt(RoomFields.format(room.getCreatedAt()));
        return xml;
    }

    public static Room toRoom(RoomXml xml, int record) {
        Room room = new Room();
        room.setId(RoomFields.parseLong(xml.getId(), record, Constants.ROOM_FIELD_ID));
        room.setName(RoomFields.parseText(xml.getName()));
        room.setDescription(RoomFields.parseText(xml.getDescription()));
        room.setCapacity(RoomFields.parseInt(xml.getCapacity(), record, Constants.ROOM_FIELD_CAPACITY));
        room.setFloor(RoomFields.parseInt(xml.getFloor(), record, Constants.ROOM_FIELD_FLOOR));
        room.setBuilding(RoomFields.parseText(xml.getBuilding()));
        room.setHourlyRate(RoomFields.parseDecimal(xml.getHourlyRate(), record, Constants.ROOM_FIELD_HOURLY_RATE));
        room.setStatus(RoomFields.parseStatus(xml.getStatus(), record, Constants.ROOM_FIELD_STATUS));
        room.setAreaSqm(RoomFields.parseDouble(xml.getAreaSqm(), record, Constants.ROOM_FIELD_AREA_SQM));
        room.setHasProjector(RoomFields.parseBoolean(xml.getHasProjector(), record, Constants.ROOM_FIELD_HAS_PROJECTOR));
        room.setHasWhiteboard(RoomFields.parseBoolean(xml.getHasWhiteboard(), record,
                Constants.ROOM_FIELD_HAS_WHITEBOARD));
        room.setCreatedAt(RoomFields.parseDateTime(xml.getCreatedAt(), record, Constants.ROOM_FIELD_CREATED_AT));
        return room;
    }
}