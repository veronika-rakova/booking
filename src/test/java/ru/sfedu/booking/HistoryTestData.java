package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.notifications.NotificationType;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PaymentStatus;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.User;
import ru.sfedu.booking.model.users.UserStatus;

public final class HistoryTestData {

    public static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

    private HistoryTestData() {
    }

    public static Room createRoom() {
        Room room = new Room();
        room.setId(1L);
        room.setName("Blue");
        room.setDescription("Переговорная на 10 человек");
        room.setCapacity(10);
        room.setFloor(2);
        room.setBuilding("A");
        room.setHourlyRate(new BigDecimal("1000.00"));
        room.setStatus(RoomStatus.AVAILABLE);
        room.setAreaSqm(25.5);
        room.setHasProjector(true);
        room.setHasWhiteboard(false);
        room.setCreatedAt(NOW.minusDays(30));
        room.getSlots().add(createSlot(room, 1L, DayOfWeek.MONDAY));
        room.getSlots().add(createSlot(room, 2L, DayOfWeek.TUESDAY));
        return room;
    }

    private static AvailabilitySlot createSlot(Room room, Long id, DayOfWeek day) {
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setId(id);
        slot.setDayOfWeek(day);
        slot.setOpenTime(LocalTime.of(9, 0));
        slot.setCloseTime(LocalTime.of(18, 0));
        slot.setActive(true);
        slot.setRoom(room);
        return slot;
    }

    public static Client createClient() {
        Client client = new Client();
        fillUser(client, 1L, "alice@example.com", "Alice");
        client.setLoyaltyPoints(120);
        client.setCompanyName("ООО Ромашка");
        client.setPreferredPaymentMethod(PaymentMethod.CARD);
        return client;
    }

    public static Admin createAdmin() {
        Admin admin = new Admin();
        fillUser(admin, 2L, "admin@example.com", "Admin");
        admin.setAdminLevel(3);
        admin.setDepartment("Support");
        return admin;
    }

    private static void fillUser(User user, Long id, String email, String firstName) {
        user.setId(id);
        user.setEmail(email);
        user.setPasswordHash("hash-" + id);
        user.setFirstName(firstName);
        user.setLastName("Smith");
        user.setPhone("+79990000000");
        user.setDateOfBirth(LocalDate.of(2000, 5, 17));
        user.setRegisteredAt(NOW.minusYears(1));
        user.setLastLoginAt(NOW.minusHours(2));
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
    }

    public static Booking createBooking() {
        Client client = createClient();
        Room room = createRoom();

        Booking booking = new Booking();
        booking.setId(10L);
        booking.setStartTime(LocalDateTime.of(2026, 12, 10, 10, 0));
        booking.setEndTime(LocalDateTime.of(2026, 12, 10, 12, 0));
        booking.setTotalPrice(new BigDecimal("2000.00"));
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCreatedAt(NOW);
        booking.setAttendeesCount(6);
        booking.setClient(client);
        booking.setRoom(room);
        client.getBookings().add(booking);

        PromoCode promoCode = new PromoCode();
        promoCode.setId(5L);
        promoCode.setCode("SALE10");
        promoCode.setDiscountPercent(10);
        promoCode.setValidFrom(LocalDate.of(2026, 1, 1));
        promoCode.setValidTo(LocalDate.of(2026, 12, 31));
        promoCode.setActive(true);

        Payment payment = new Payment();
        payment.setId(20L);
        payment.setAmount(new BigDecimal("1800.00"));
        payment.setMethod(PaymentMethod.CARD);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(NOW.plusMinutes(5));
        payment.setTransactionId("TX-20");
        payment.setPromoCode(promoCode);
        payment.setBooking(booking);
        booking.setPayment(payment);

        Invoice invoice = new Invoice();
        invoice.setId(30L);
        invoice.setNumber("INV-30");
        invoice.setIssuedAt(NOW);
        invoice.setDueAt(NOW.plusDays(3));
        invoice.setTotalAmount(new BigDecimal("1800.00"));
        invoice.setPaid(true);
        invoice.setPayment(payment);
        payment.setInvoice(invoice);

        Refund refund = new Refund();
        refund.setId(40L);
        refund.setAmount(new BigDecimal("900.50"));
        refund.setReason("Частичный возврат");
        refund.setCreatedAt(NOW.plusDays(1));
        refund.setPayment(payment);
        payment.setRefund(refund);

        Review review = new Review();
        review.setId(50L);
        review.setRating(5);
        review.setComment("Отличная переговорная");
        review.setCreatedAt(NOW.plusDays(10));
        review.setBooking(booking);
        booking.setReview(review);

        return booking;
    }

    public static Notification createNotification(User user) {
        Notification notification = new Notification();
        notification.setId(60L);
        notification.setType(NotificationType.BOOKING_CONFIRMED);
        notification.setMessage("Бронирование подтверждено");
        notification.setRead(false);
        notification.setCreatedAt(NOW);
        notification.setSentAt(NOW.plusMinutes(1));
        notification.setUser(user);
        return notification;
    }
}