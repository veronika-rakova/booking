package ru.sfedu.booking.utils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.HistoryTestData;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.model.users.Client;

public class JsonConverterTest {

    private void assertMongoCompatible(Object value) {
        if (value == null || value instanceof String || value instanceof Integer || value instanceof Long
                || value instanceof Double || value instanceof Boolean) {
            return;
        }
        if (value instanceof Map) {
            ((Map<?, ?>) value).values().forEach(this::assertMongoCompatible);
            return;
        }
        if (value instanceof List) {
            ((List<?>) value).forEach(this::assertMongoCompatible);
            return;
        }
        Assert.fail("Type is not supported by MongoDB without codecs: " + value.getClass().getName());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> child(Map<String, Object> map, String key) {
        return (Map<String, Object>) map.get(key);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> children(Map<String, Object> map, String key) {
        return (List<Map<String, Object>>) map.get(key);
    }

    @Test
    public void testRoomRoundTrip() {
        Room room = HistoryTestData.createRoom();
        Map<String, Object> map = JsonConverter.objectToMap(room);
        System.out.println("Room map: " + map);
        assertMongoCompatible(map);
        Assert.assertEquals("1000.00", map.get("hourlyRate"));
        Assert.assertEquals("AVAILABLE", map.get("status"));
        Assert.assertEquals(Boolean.TRUE, map.get("hasProjector"));
        Assert.assertTrue(map.get("createdAt") instanceof String);
        Assert.assertEquals(2, children(map, "slots").size());
        Assert.assertFalse(children(map, "slots").get(0).containsKey("room"));

        Room restored = JsonConverter.mapToObject(map, Room.class);
        System.out.println("Room restored: " + restored.getName() + ", slots: " + restored.getSlots().size());
        Assert.assertEquals(room.getName(), restored.getName());
        Assert.assertEquals(room.getHourlyRate(), restored.getHourlyRate());
        Assert.assertEquals(room.getCreatedAt(), restored.getCreatedAt());
        Assert.assertTrue(restored.hasProjector());
        Assert.assertFalse(restored.hasWhiteboard());
        Assert.assertEquals(2, restored.getSlots().size());
        Assert.assertEquals(room.getSlots().get(0).getOpenTime(), restored.getSlots().get(0).getOpenTime());
        Assert.assertSame(restored, restored.getSlots().get(0).getRoom());
        Assert.assertEquals(map, JsonConverter.objectToMap(restored));
    }

    @Test
    public void testClientRoundTrip() {
        Client client = HistoryTestData.createClient();
        Map<String, Object> map = JsonConverter.objectToMap(client);
        System.out.println("Client map: " + map);
        assertMongoCompatible(map);
        Assert.assertEquals(Constants.JSON_USER_TYPE_CLIENT, map.get(Constants.JSON_USER_TYPE_PROPERTY));
        Assert.assertEquals(Boolean.TRUE, map.get("isEmailVerified"));

        Client restored = JsonConverter.mapToObject(map, Client.class);
        Assert.assertEquals(client.getEmail(), restored.getEmail());
        Assert.assertEquals(client.getDateOfBirth(), restored.getDateOfBirth());
        Assert.assertEquals(client.getCompanyName(), restored.getCompanyName());
        Assert.assertTrue(restored.isEmailVerified());
        Assert.assertEquals(map, JsonConverter.objectToMap(restored));
    }

    @Test
    public void testAdminRoundTrip() {
        Admin admin = HistoryTestData.createAdmin();
        Map<String, Object> map = JsonConverter.objectToMap(admin);
        System.out.println("Admin map: " + map);
        assertMongoCompatible(map);
        Assert.assertEquals(Constants.JSON_USER_TYPE_ADMIN, map.get(Constants.JSON_USER_TYPE_PROPERTY));

        Admin restored = JsonConverter.mapToObject(map, Admin.class);
        Assert.assertEquals(admin.getAdminLevel(), restored.getAdminLevel());
        Assert.assertEquals(admin.getDepartment(), restored.getDepartment());
        Assert.assertEquals(map, JsonConverter.objectToMap(restored));
    }

    @Test
    public void testBookingFullGraphRoundTrip() {
        Booking booking = HistoryTestData.createBooking();
        Map<String, Object> map = JsonConverter.objectToMap(booking);
        System.out.println("Booking map: " + map);
        assertMongoCompatible(map);
        Assert.assertEquals("2000.00", map.get("totalPrice"));
        Assert.assertEquals("CONFIRMED", map.get("status"));
        Assert.assertFalse(child(map, "client").containsKey("bookings"));
        Assert.assertFalse(child(map, "payment").containsKey("booking"));
        Assert.assertFalse(child(child(map, "payment"), "invoice").containsKey("payment"));
        Assert.assertFalse(child(child(map, "payment"), "refund").containsKey("payment"));
        Assert.assertFalse(child(map, "review").containsKey("booking"));
        Assert.assertEquals("SALE10", child(child(map, "payment"), "promoCode").get("code"));

        Booking restored = JsonConverter.mapToObject(map, Booking.class);
        Payment payment = restored.getPayment();
        System.out.println("Booking restored: id = " + restored.getId() + ", client = " + restored.getClient().getEmail()
                + ", payment = " + payment.getAmount() + ", refund = " + payment.getRefund().getAmount());
        Assert.assertEquals(booking.getStartTime(), restored.getStartTime());
        Assert.assertEquals(new BigDecimal("900.50"), payment.getRefund().getAmount());
        Assert.assertEquals("INV-30", payment.getInvoice().getNumber());
        Assert.assertEquals(10, payment.getPromoCode().getDiscountPercent());
        Assert.assertEquals(5, restored.getReview().getRating());
        Assert.assertEquals(2, restored.getRoom().getSlots().size());
        Assert.assertSame(restored, payment.getBooking());
        Assert.assertSame(payment, payment.getInvoice().getPayment());
        Assert.assertSame(restored, restored.getReview().getBooking());
        Assert.assertTrue(restored.getClient().getBookings().isEmpty());
        Assert.assertEquals(map, JsonConverter.objectToMap(restored));
    }

    @Test
    public void testNotificationWithUser() {
        Notification toClient = HistoryTestData.createNotification(HistoryTestData.createClient());
        Notification toAdmin = HistoryTestData.createNotification(HistoryTestData.createAdmin());
        Map<String, Object> clientMap = JsonConverter.objectToMap(toClient);
        Map<String, Object> adminMap = JsonConverter.objectToMap(toAdmin);
        System.out.println("Notification to client: " + clientMap);
        System.out.println("Notification to admin: " + adminMap);
        assertMongoCompatible(clientMap);
        assertMongoCompatible(adminMap);

        Notification restoredClient = JsonConverter.mapToObject(clientMap, Notification.class);
        Notification restoredAdmin = JsonConverter.mapToObject(adminMap, Notification.class);
        Assert.assertTrue(restoredClient.getUser() instanceof Client);
        Assert.assertTrue(restoredAdmin.getUser() instanceof Admin);
        Assert.assertFalse(restoredClient.isRead());
        Assert.assertEquals(toClient.getMessage(), restoredClient.getMessage());
        Assert.assertEquals(clientMap, JsonConverter.objectToMap(restoredClient));
        Assert.assertEquals(adminMap, JsonConverter.objectToMap(restoredAdmin));
    }

    @Test
    public void testNoRecursionForClientWithBookings() {
        Booking booking = HistoryTestData.createBooking();
        Client client = booking.getClient();
        Map<String, Object> map = JsonConverter.objectToMap(client);
        System.out.println("Client with bookings: " + map);
        assertMongoCompatible(map);
        List<Map<String, Object>> bookings = children(map, "bookings");
        Assert.assertEquals(1, bookings.size());
        Assert.assertFalse(bookings.get(0).containsKey("client"));
        Assert.assertTrue(bookings.get(0).containsKey("payment"));
    }

    @Test
    public void testJsonArrayToObjectList() {
        Room first = HistoryTestData.createRoom();
        Room second = HistoryTestData.createRoom();
        second.setId(2L);
        second.setName("Green");
        List<Map<String, Object>> array = JsonConverter.objectListToJsonArray(Arrays.asList(first, second));
        List<Room> rooms = JsonConverter.jsonArrayToObjectList(array, Room.class);
        System.out.println("Rooms from json array: " + rooms.size() + ", names: " + rooms.get(0).getName()
                + ", " + rooms.get(1).getName());
        Assert.assertEquals(2, array.size());
        Assert.assertEquals(2, rooms.size());
        Assert.assertEquals("Green", rooms.get(1).getName());
        Assert.assertEquals(array, JsonConverter.objectListToJsonArray(rooms));
    }

    @Test(expected = ClassCastException.class)
    public void testJsonArrayToObjectListWrongData() {
        Map<String, Object> wrong = new LinkedHashMap<>();
        wrong.put("capacity", "not a number");
        List<Map<String, Object>> array = new ArrayList<>();
        array.add(wrong);
        JsonConverter.jsonArrayToObjectList(array, Room.class);
    }

    @Test
    public void testNullValues() {
        Map<String, Object> map = JsonConverter.objectToMap(null);
        List<Map<String, Object>> array = JsonConverter.objectListToJsonArray(null);
        System.out.println("Null conversion: " + map + ", " + array);
        Assert.assertTrue(map.isEmpty());
        Assert.assertTrue(array.isEmpty());
    }

    @Test
    public void testBookingStatusAfterOperation() {
        Booking booking = HistoryTestData.createBooking();
        booking.setStatus(BookingStatus.CANCELLED);
        Map<String, Object> map = JsonConverter.objectToMap(booking);
        System.out.println("Booking status in snapshot: " + map.get("status"));
        Assert.assertEquals("CANCELLED", map.get("status"));
    }
}