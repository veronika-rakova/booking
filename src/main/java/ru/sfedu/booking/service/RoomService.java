package ru.sfedu.booking.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.utils.CollectionUtils;
import ru.sfedu.booking.utils.MoneyUtils;

public class RoomService {

    private static final Logger log = Logger.getLogger(RoomService.class);

    public List<Room> getAvailableRooms(List<Room> rooms) {
        log.debug("getAvailableRooms[0]: start");
        List<Room> result = CollectionUtils.filter(rooms, byStatus(RoomStatus.AVAILABLE));
        log.debug("getAvailableRooms[1]: room ids = " + ids(result));
        log.info("getAvailableRooms[2]: available rooms count = " + result.size());
        return result;
    }

    public List<Room> filterRooms(List<Room> rooms, Predicate<Room> condition) {
        log.debug("filterRooms[0]: start");
        List<Room> result = CollectionUtils.filter(rooms, condition);
        log.debug("filterRooms[1]: finished, room ids = " + ids(result));
        return result;
    }

    public List<Room> sortRooms(List<Room> rooms, Comparator<Room> comparator) {
        log.debug("sortRooms[0]: start");
        List<Room> result = CollectionUtils.sort(rooms, comparator);
        log.debug("sortRooms[1]: finished, room ids in order = " + ids(result));
        return result;
    }

    public Optional<Room> getRoomInfo(List<Room> rooms, Long roomId) {
        log.debug("getRoomInfo[0]: start, roomId = " + roomId);
        if (roomId == null) {
            log.error("getRoomInfo[1]: roomId is null");
            return Optional.empty();
        }
        Optional<Room> result = CollectionUtils.findFirst(rooms, room -> roomId.equals(room.getId()));
        if (result.isEmpty()) {
            log.warn("getRoomInfo[2]: room with id " + roomId + " not found");
            return result;
        }
        Room room = result.get();
        log.debug("getRoomInfo[3]: found room: name = " + room.getName() + ", capacity = " + room.getCapacity()
                + ", hourlyRate = " + room.getHourlyRate() + ", status = " + room.getStatus()
                + ", projector = " + room.hasProjector() + ", whiteboard = " + room.hasWhiteboard());
        return result;
    }

    public Optional<Room> addRoom(List<Room> rooms, Room room, LocalDateTime now) {
        log.debug("addRoom[0]: start, room name = " + (room == null ? null : room.getName()) + ", now = " + now);
        if (rooms == null || room == null || now == null) {
            log.error("addRoom[1]: rooms, room or now is null");
            return Optional.empty();
        }
        if (!isValidRoom(room)) {
            log.error("addRoom[2]: room data is invalid, room is not added");
            return Optional.empty();
        }
        if (isNameTaken(rooms, room.getName(), null)) {
            log.warn("addRoom[3]: room with name '" + room.getName() + "' already exists");
            return Optional.empty();
        }
        room.setId(CollectionUtils.nextId(rooms, Room::getId));
        room.setHourlyRate(MoneyUtils.round(room.getHourlyRate()));
        room.setCreatedAt(now);
        if (room.getStatus() == null) {
            log.debug("addRoom[4]: status is null, set AVAILABLE");
            room.setStatus(RoomStatus.AVAILABLE);
        }
        rooms.add(room);
        log.info("addRoom[5]: room added, id = " + room.getId() + ", name = " + room.getName());
        return Optional.of(room);
    }

    public Optional<Room> updateRoom(List<Room> rooms, Room changes) {
        log.debug("updateRoom[0]: start, room id = " + (changes == null ? null : changes.getId()));
        if (rooms == null || changes == null || changes.getId() == null) {
            log.error("updateRoom[1]: rooms, changes or changes id is null");
            return Optional.empty();
        }
        Optional<Room> existing = CollectionUtils.findFirst(rooms, room -> changes.getId().equals(room.getId()));
        if (existing.isEmpty()) {
            log.warn("updateRoom[2]: room with id " + changes.getId() + " not found");
            return Optional.empty();
        }
        if (!isValidRoom(changes)) {
            log.error("updateRoom[3]: new room data is invalid, room is not changed");
            return Optional.empty();
        }
        if (isNameTaken(rooms, changes.getName(), changes.getId())) {
            log.warn("updateRoom[4]: another room with name '" + changes.getName() + "' already exists");
            return Optional.empty();
        }
        Room room = existing.get();
        log.debug("updateRoom[5]: old values: name = " + room.getName() + ", capacity = " + room.getCapacity()
                + ", hourlyRate = " + room.getHourlyRate() + ", status = " + room.getStatus());
        room.setName(changes.getName());
        room.setDescription(changes.getDescription());
        room.setCapacity(changes.getCapacity());
        room.setFloor(changes.getFloor());
        room.setBuilding(changes.getBuilding());
        room.setHourlyRate(MoneyUtils.round(changes.getHourlyRate()));
        room.setAreaSqm(changes.getAreaSqm());
        room.setHasProjector(changes.hasProjector());
        room.setHasWhiteboard(changes.hasWhiteboard());
        if (changes.getStatus() != null) {
            room.setStatus(changes.getStatus());
        }
        log.debug("updateRoom[6]: new values: name = " + room.getName() + ", capacity = " + room.getCapacity()
                + ", hourlyRate = " + room.getHourlyRate() + ", status = " + room.getStatus());
        log.info("updateRoom[7]: room updated, id = " + room.getId());
        return Optional.of(room);
    }

    public boolean deleteRoom(List<Room> rooms, List<Booking> bookings, Long roomId) {
        log.debug("deleteRoom[0]: start, roomId = " + roomId);
        if (rooms == null || roomId == null) {
            log.error("deleteRoom[1]: rooms or roomId is null");
            return false;
        }
        Optional<Room> existing = CollectionUtils.findFirst(rooms, room -> roomId.equals(room.getId()));
        if (existing.isEmpty()) {
            log.warn("deleteRoom[2]: room with id " + roomId + " not found");
            return false;
        }
        List<Booking> activeBookings = CollectionUtils.filter(bookings, booking -> booking.getRoom() != null
                && roomId.equals(booking.getRoom().getId())
                && (booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED));
        log.debug("deleteRoom[3]: active bookings of the room = " + activeBookings.size());
        if (!activeBookings.isEmpty()) {
            log.warn("deleteRoom[4]: room " + roomId + " has active bookings, it cannot be deleted");
            return false;
        }
        rooms.remove(existing.get());
        log.info("deleteRoom[5]: room deleted, id = " + roomId + ", rooms left = " + rooms.size());
        return true;
    }

    public static Predicate<Room> byStatus(RoomStatus status) {
        return room -> room.getStatus() == status;
    }

    public static Predicate<Room> byMinCapacity(int minCapacity) {
        return room -> room.getCapacity() >= minCapacity;
    }

    public static Predicate<Room> byMaxHourlyRate(BigDecimal maxHourlyRate) {
        return room -> room.getHourlyRate() != null && maxHourlyRate != null
                && room.getHourlyRate().compareTo(maxHourlyRate) <= 0;
    }

    public static Predicate<Room> byBuilding(String building) {
        return room -> room.getBuilding() != null && room.getBuilding().equalsIgnoreCase(building);
    }

    public static Predicate<Room> withProjector() {
        return Room::hasProjector;
    }

    public static Predicate<Room> withWhiteboard() {
        return Room::hasWhiteboard;
    }

    public static Comparator<Room> byName() {
        return Comparator.comparing(Room::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
    }

    public static Comparator<Room> byHourlyRate() {
        return Comparator.comparing(Room::getHourlyRate, Comparator.nullsLast(Comparator.<BigDecimal>naturalOrder()));
    }

    public static Comparator<Room> byCapacity() {
        return Comparator.comparingInt(Room::getCapacity);
    }

    private boolean isValidRoom(Room room) {
        if (room.getName() == null || room.getName().isBlank()) {
            log.error("isValidRoom[1]: name is empty");
            return false;
        }
        if (room.getCapacity() <= 0) {
            log.error("isValidRoom[2]: capacity must be > 0, got " + room.getCapacity());
            return false;
        }
        if (room.getHourlyRate() == null || room.getHourlyRate().signum() <= 0) {
            log.error("isValidRoom[3]: hourlyRate must be > 0, got " + room.getHourlyRate());
            return false;
        }
        if (room.getAreaSqm() < 0) {
            log.error("isValidRoom[4]: areaSqm must be >= 0, got " + room.getAreaSqm());
            return false;
        }
        log.debug("isValidRoom[5]: room data is valid");
        return true;
    }

    private boolean isNameTaken(List<Room> rooms, String name, Long excludedId) {
        boolean result = rooms.stream()
                .filter(Objects::nonNull)
                .anyMatch(room -> room.getName() != null
                        && room.getName().trim().equalsIgnoreCase(name.trim())
                        && !Objects.equals(room.getId(), excludedId));
        log.debug("isNameTaken[0]: name = " + name + ", excludedId = " + excludedId + ", taken = " + result);
        return result;
    }

    private String ids(List<Room> rooms) {
        return rooms.stream()
                .map(room -> String.valueOf(room.getId()))
                .collect(Collectors.joining(", ", "[", "]"));
    }
}