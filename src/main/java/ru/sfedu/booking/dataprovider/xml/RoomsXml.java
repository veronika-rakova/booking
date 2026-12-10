package ru.sfedu.booking.dataprovider.xml;

import java.util.ArrayList;
import java.util.List;

import org.simpleframework.xml.ElementList;
import org.simpleframework.xml.Root;

import ru.sfedu.booking.Constants;

@Root(name = Constants.XML_ROOMS_ROOT)
public class RoomsXml {

    @ElementList(inline = true, entry = Constants.XML_ROOM_ELEMENT, required = false)
    private List<RoomXml> rooms = new ArrayList<>();

    public List<RoomXml> getRooms() {
        return rooms;
    }

    public void setRooms(List<RoomXml> rooms) {
        this.rooms = rooms;
    }
}