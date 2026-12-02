package ru.sfedu.booking;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.service.RoomService;

public class RoomManagementTest extends ClientFixture {

    @Test
    public void testGetAvailableRoomsReturnsOnlyAvailable() {
        List<Room> result = api.getAvailableRooms(rooms);
        System.out.println("Available rooms: " + names(result));
        Assert.assertEquals(2, result.size());
        Assert.assertTrue(result.contains(blueRoom));
        Assert.assertTrue(result.contains(greenRoom));
        Assert.assertFalse(result.contains(redRoom));
    }

    @Test
    public void testGetAvailableRoomsEmptyList() {
        List<Room> result = api.getAvailableRooms(new ArrayList<>());
        System.out.println("Available rooms in empty list: " + result.size());
        Assert.assertTrue(result.isEmpty());
    }

    @Test
    public void testGetAvailableRoomsNullList() {
        List<Room> result = api.getAvailableRooms(null);
        System.out.println("Available rooms for null list: " + result.size());
        Assert.assertNotNull(result);
        Assert.assertTrue(result.isEmpty());
    }

    @Test
    public void testFilterRoomsByProjectorAndCapacity() {
        List<Room> result = api.filterRooms(rooms, RoomService.withProjector().and(RoomService.byMinCapacity(10)));
        System.out.println("Rooms with projector and capacity >= 10: " + names(result));
        Assert.assertEquals(2, result.size());
        Assert.assertTrue(result.contains(blueRoom));
        Assert.assertTrue(result.contains(redRoom));
    }

    @Test
    public void testFilterRoomsByMaxRateAndBuilding() {
        List<Room> byRate = api.filterRooms(rooms, RoomService.byMaxHourlyRate(new BigDecimal("1000.00")));
        List<Room> byBuilding = api.filterRooms(rooms, RoomService.byBuilding("a"));
        System.out.println("Rooms with rate <= 1000: " + names(byRate));
        System.out.println("Rooms in building A: " + names(byBuilding));
        Assert.assertEquals(2, byRate.size());
        Assert.assertFalse(byRate.contains(redRoom));
        Assert.assertEquals(2, byBuilding.size());
        Assert.assertFalse(byBuilding.contains(greenRoom));
    }

    @Test
    public void testFilterRoomsNoMatches() {
        List<Room> result = api.filterRooms(rooms, RoomService.byMinCapacity(100));
        System.out.println("Rooms with capacity >= 100: " + names(result));
        Assert.assertTrue(result.isEmpty());
    }

    @Test
    public void testFilterRoomsNullConditionReturnsAll() {
        List<Room> result = api.filterRooms(rooms, null);
        System.out.println("Rooms with null condition: " + names(result));
        Assert.assertEquals(3, result.size());
    }

    @Test
    public void testSortRoomsByHourlyRate() {
        List<Room> result = api.sortRooms(rooms, RoomService.byHourlyRate());
        System.out.println("Rooms sorted by rate: " + names(result));
        Assert.assertEquals("Green", result.get(0).getName());
        Assert.assertEquals("Blue", result.get(1).getName());
        Assert.assertEquals("Red", result.get(2).getName());
    }

    @Test
    public void testSortRoomsByCapacityReversed() {
        List<Room> result = api.sortRooms(rooms, RoomService.byCapacity().reversed());
        System.out.println("Rooms sorted by capacity desc: " + names(result));
        Assert.assertEquals("Red", result.get(0).getName());
        Assert.assertEquals("Green", result.get(2).getName());
        Assert.assertEquals("Blue", rooms.get(0).getName());
    }

    @Test
    public void testSortRoomsByNameEmptyList() {
        List<Room> result = api.sortRooms(new ArrayList<>(), RoomService.byName());
        System.out.println("Sorted empty list size: " + result.size());
        Assert.assertTrue(result.isEmpty());
    }

    @Test
    public void testGetRoomInfoFound() {
        Optional<Room> result = api.getRoomInfo(rooms, 2L);
        System.out.println("Room info: " + result.map(Room::getName).orElse("not found"));
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals("Green", result.get().getName());
        Assert.assertEquals(4, result.get().getCapacity());
    }

    @Test
    public void testGetRoomInfoNotFoundAndNullId() {
        Optional<Room> notFound = api.getRoomInfo(rooms, 99L);
        Optional<Room> nullId = api.getRoomInfo(rooms, null);
        System.out.println("Room 99 found: " + notFound.isPresent() + ", null id found: " + nullId.isPresent());
        Assert.assertFalse(notFound.isPresent());
        Assert.assertFalse(nullId.isPresent());
    }

    @Test
    public void testAddRoomSuccess() {
        Room room = newRoom("Yellow", 6, "750.555");
        Optional<Room> result = api.addRoom(rooms, room, now);
        System.out.println("Added room id: " + result.map(Room::getId).orElse(null)
                + ", rate: " + result.map(Room::getHourlyRate).orElse(null));
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(Long.valueOf(4L), result.get().getId());
        Assert.assertEquals(new BigDecimal("750.56"), result.get().getHourlyRate());
        Assert.assertEquals(RoomStatus.AVAILABLE, result.get().getStatus());
        Assert.assertEquals(now, result.get().getCreatedAt());
        Assert.assertEquals(4, rooms.size());
    }

    @Test
    public void testAddRoomDuplicateName() {
        Optional<Room> result = api.addRoom(rooms, newRoom("blue", 5, "100"), now);
        System.out.println("Duplicate room added: " + result.isPresent());
        Assert.assertFalse(result.isPresent());
        Assert.assertEquals(3, rooms.size());
    }

    @Test
    public void testAddRoomInvalidData() {
        Optional<Room> zeroCapacity = api.addRoom(rooms, newRoom("Zero", 0, "100"), now);
        Optional<Room> noRate = api.addRoom(rooms, newRoom("NoRate", 5, null), now);
        Optional<Room> nullRoom = api.addRoom(rooms, null, now);
        System.out.println("Zero capacity: " + zeroCapacity.isPresent() + ", no rate: " + noRate.isPresent()
                + ", null room: " + nullRoom.isPresent());
        Assert.assertFalse(zeroCapacity.isPresent());
        Assert.assertFalse(noRate.isPresent());
        Assert.assertFalse(nullRoom.isPresent());
        Assert.assertEquals(3, rooms.size());
    }

    @Test
    public void testUpdateRoomSuccess() {
        Room changes = newRoom("Blue Premium", 12, "1200");
        changes.setId(1L);
        changes.setHasProjector(true);
        Optional<Room> result = api.updateRoom(rooms, changes);
        System.out.println("Updated room: " + result.map(Room::getName).orElse("not updated")
                + ", capacity: " + blueRoom.getCapacity());
        Assert.assertTrue(result.isPresent());
        Assert.assertSame(blueRoom, result.get());
        Assert.assertEquals("Blue Premium", blueRoom.getName());
        Assert.assertEquals(12, blueRoom.getCapacity());
        Assert.assertEquals(new BigDecimal("1200.00"), blueRoom.getHourlyRate());
        Assert.assertEquals(6, blueRoom.getSlots().size());
    }

    @Test
    public void testUpdateRoomNotFoundOrDuplicateName() {
        Room unknown = newRoom("Ghost", 5, "100");
        unknown.setId(99L);
        Room duplicate = newRoom("Green", 5, "100");
        duplicate.setId(1L);
        Optional<Room> notFound = api.updateRoom(rooms, unknown);
        Optional<Room> duplicateName = api.updateRoom(rooms, duplicate);
        System.out.println("Unknown updated: " + notFound.isPresent() + ", duplicate updated: " + duplicateName.isPresent());
        Assert.assertFalse(notFound.isPresent());
        Assert.assertFalse(duplicateName.isPresent());
        Assert.assertEquals("Blue", blueRoom.getName());
    }

    @Test
    public void testDeleteRoomWithoutActiveBookings() {
        boolean result = api.deleteRoom(rooms, bookings, 3L);
        System.out.println("Red room deleted: " + result + ", rooms left: " + names(rooms));
        Assert.assertTrue(result);
        Assert.assertEquals(2, rooms.size());
        Assert.assertFalse(rooms.contains(redRoom));
    }

    @Test
    public void testDeleteRoomWithActiveBookings() {
        boolean result = api.deleteRoom(rooms, bookings, 1L);
        System.out.println("Blue room deleted: " + result);
        Assert.assertFalse(result);
        Assert.assertTrue(rooms.contains(blueRoom));
    }

    @Test
    public void testDeleteRoomNotFound() {
        boolean result = api.deleteRoom(rooms, bookings, 99L);
        System.out.println("Room 99 deleted: " + result);
        Assert.assertFalse(result);
        Assert.assertEquals(3, rooms.size());
    }

    private String names(List<Room> list) {
        List<String> names = new ArrayList<>();
        for (Room room : list) {
            names.add(room.getName());
        }
        return names.toString();
    }
}