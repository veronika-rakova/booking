package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.Before;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PaymentStatus;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.repository.DataStorage;

public abstract class ClientFixture {

    protected BookingClient api;
    protected LocalDateTime now;

    protected List<Room> rooms;
    protected Room blueRoom;
    protected Room greenRoom;
    protected Room redRoom;

    protected Client alice;
    protected Client bob;

    protected List<Booking> bookings;
    protected Booking completedBooking;
    protected Booking cancelledBooking;
    protected Booking confirmedBooking;

    protected List<Payment> payments;
    protected Payment alicePayment;
    protected Payment bobPayment;

    protected List<PromoCode> promoCodes;
    protected PromoCode sale10;
    protected PromoCode expired20;
    protected PromoCode inactive15;

    @Before
    public void setUp() {
        api = new BookingClient(DataStorage.inMemory());
        now = LocalDateTime.of(2026, 12, 1, 9, 0);

        blueRoom = room(1L, "Blue", 10, "1000.00", "A", true, true, RoomStatus.AVAILABLE);
        for (DayOfWeek day : new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY}) {
            blueRoom.getSlots().add(slot(blueRoom, day, 9, 18, true));
        }
        blueRoom.getSlots().add(slot(blueRoom, DayOfWeek.SATURDAY, 10, 16, false));

        greenRoom = room(2L, "Green", 4, "500.00", "B", false, true, RoomStatus.AVAILABLE);
        for (DayOfWeek day : DayOfWeek.values()) {
            greenRoom.getSlots().add(slot(greenRoom, day, 8, 20, true));
        }

        redRoom = room(3L, "Red", 20, "2500.00", "A", true, false, RoomStatus.MAINTENANCE);

        rooms = new ArrayList<>();
        rooms.add(blueRoom);
        rooms.add(greenRoom);
        rooms.add(redRoom);

        alice = new Client();
        alice.setId(1L);
        alice.setFirstName("Alice");
        alice.setEmail("alice@example.com");
        alice.setPreferredPaymentMethod(PaymentMethod.CARD);

        bob = new Client();
        bob.setId(2L);
        bob.setFirstName("Bob");
        bob.setEmail("bob@example.com");

        bookings = new ArrayList<>();
        payments = new ArrayList<>();

        completedBooking = booking(1L, alice, blueRoom, LocalDateTime.of(2026, 11, 20, 10, 0),
                LocalDateTime.of(2026, 11, 20, 12, 0), "2000.00", BookingStatus.COMPLETED);
        alicePayment = payment(1L, completedBooking, "2000.00", PaymentMethod.CARD);

        cancelledBooking = booking(2L, alice, greenRoom, LocalDateTime.of(2026, 11, 25, 14, 0),
                LocalDateTime.of(2026, 11, 25, 15, 0), "500.00", BookingStatus.CANCELLED);
        cancelledBooking.setCancelledAt(LocalDateTime.of(2026, 11, 24, 18, 0));
        cancelledBooking.setCancellationReason("Meeting moved");

        confirmedBooking = booking(3L, bob, blueRoom, LocalDateTime.of(2026, 12, 3, 10, 0),
                LocalDateTime.of(2026, 12, 3, 11, 0), "1000.00", BookingStatus.CONFIRMED);
        bobPayment = payment(2L, confirmedBooking, "1000.00", PaymentMethod.SBP);

        promoCodes = new ArrayList<>();
        sale10 = promo(1L, "SALE10", 10, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), true);
        expired20 = promo(2L, "OLD20", 20, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), true);
        inactive15 = promo(3L, "OFF15", 15, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), false);
    }

    protected Room newRoom(String name, int capacity, String hourlyRate) {
        Room room = new Room();
        room.setName(name);
        room.setCapacity(capacity);
        room.setHourlyRate(hourlyRate == null ? null : new BigDecimal(hourlyRate));
        room.setBuilding("C");
        room.setAreaSqm(30.0);
        return room;
    }

    private Room room(Long id, String name, int capacity, String rate, String building,
                      boolean projector, boolean whiteboard, RoomStatus status) {
        Room room = new Room();
        room.setId(id);
        room.setName(name);
        room.setDescription(name + " meeting room");
        room.setCapacity(capacity);
        room.setFloor(1);
        room.setBuilding(building);
        room.setHourlyRate(new BigDecimal(rate));
        room.setStatus(status);
        room.setAreaSqm(25.5);
        room.setHasProjector(projector);
        room.setHasWhiteboard(whiteboard);
        room.setCreatedAt(LocalDateTime.of(2026, 1, 10, 12, 0));
        return room;
    }

    private AvailabilitySlot slot(Room room, DayOfWeek day, int openHour, int closeHour, boolean active) {
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setId((long) (room.getSlots().size() + 1));
        slot.setDayOfWeek(day);
        slot.setOpenTime(LocalTime.of(openHour, 0));
        slot.setCloseTime(LocalTime.of(closeHour, 0));
        slot.setActive(active);
        slot.setRoom(room);
        return slot;
    }

    private Booking booking(Long id, Client client, Room room, LocalDateTime start, LocalDateTime end,
                            String price, BookingStatus status) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setClient(client);
        booking.setRoom(room);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setTotalPrice(new BigDecimal(price));
        booking.setStatus(status);
        booking.setCreatedAt(start.minusDays(3));
        booking.setAttendeesCount(3);
        client.getBookings().add(booking);
        bookings.add(booking);
        return booking;
    }

    private Payment payment(Long id, Booking booking, String amount, PaymentMethod method) {
        Payment payment = new Payment();
        payment.setId(id);
        payment.setAmount(new BigDecimal(amount));
        payment.setMethod(method);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(booking.getCreatedAt());
        payment.setTransactionId("TX-" + id);
        payment.setBooking(booking);
        booking.setPayment(payment);
        payments.add(payment);
        return payment;
    }

    private PromoCode promo(Long id, String code, int percent, LocalDate from, LocalDate to, boolean active) {
        PromoCode promoCode = new PromoCode();
        promoCode.setId(id);
        promoCode.setCode(code);
        promoCode.setDiscountPercent(percent);
        promoCode.setValidFrom(from);
        promoCode.setValidTo(to);
        promoCode.setActive(active);
        promoCodes.add(promoCode);
        return promoCode;
    }
}