package ru.sfedu.booking.service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.payments.PaymentStatus;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.model.users.UserStatus;
import ru.sfedu.booking.utils.CollectionUtils;
import ru.sfedu.booking.utils.MoneyUtils;

public class BookingService {

    private static final Logger log = Logger.getLogger(BookingService.class);

    public Optional<Booking> createBooking(List<Booking> bookings, Client client, Room room,
                                           LocalDateTime start, LocalDateTime end,
                                           int attendeesCount, LocalDateTime now) {
        log.debug("createBooking[0]: start, clientId = " + (client == null ? null : client.getId())
                + ", roomId = " + (room == null ? null : room.getId()) + ", start = " + start + ", end = " + end
                + ", attendeesCount = " + attendeesCount + ", now = " + now);
        if (bookings == null || client == null || room == null) {
            log.error("createBooking[1]: bookings, client or room is null");
            return Optional.empty();
        }
        if (room.getStatus() != RoomStatus.AVAILABLE) {
            log.warn("createBooking[2]: room " + room.getId() + " has status " + room.getStatus() + ", booking is impossible");
            return Optional.empty();
        }
        if (client.getStatus() != null && client.getStatus() != UserStatus.ACTIVE) {
            log.warn("createBooking[9]: client " + client.getId() + " has status " + client.getStatus() + ", booking is impossible");
            return Optional.empty();
        }
        if (attendeesCount <= 0) {
            log.error("createBooking[3]: attendeesCount must be > 0, got " + attendeesCount);
            return Optional.empty();
        }
        if (attendeesCount > room.getCapacity()) {
            log.warn("createBooking[4]: attendeesCount " + attendeesCount + " is greater than room capacity " + room.getCapacity());
            return Optional.empty();
        }
        if (!checkTime(bookings, room, start, end, now, null)) {
            log.warn("createBooking[5]: time check failed, booking is not created");
            return Optional.empty();
        }
        BigDecimal totalPrice = calculateTotalPrice(room, start, end);
        if (totalPrice.signum() <= 0) {
            log.error("createBooking[10]: price must be > 0, got " + totalPrice);
            return Optional.empty();
        }
        Booking booking = new Booking();
        booking.setId(CollectionUtils.nextId(bookings, Booking::getId));
        booking.setClient(client);
        booking.setRoom(room);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setAttendeesCount(attendeesCount);
        booking.setTotalPrice(totalPrice);
        booking.setStatus(BookingStatus.PENDING);
        booking.setCreatedAt(now);
        log.debug("createBooking[6]: booking object prepared, id = " + booking.getId() + ", totalPrice = " + booking.getTotalPrice());
        bookings.add(booking);
        if (client.getBookings() == null) {
            log.debug("createBooking[7]: client bookings list is null, creating new list");
            client.setBookings(new ArrayList<>());
        }
        client.getBookings().add(booking);
        log.info("createBooking[8]: booking created, id = " + booking.getId() + ", roomId = " + room.getId()
                + ", totalPrice = " + booking.getTotalPrice() + ", status = " + booking.getStatus());
        return Optional.of(booking);
    }

    public Optional<Booking> repeatBooking(List<Booking> bookings, Booking original,
                                           LocalDateTime newStart, LocalDateTime now) {
        log.debug("repeatBooking[0]: start, originalId = " + (original == null ? null : original.getId())
                + ", newStart = " + newStart + ", now = " + now);
        if (original == null || newStart == null) {
            log.error("repeatBooking[1]: original booking or newStart is null");
            return Optional.empty();
        }
        if (original.getStartTime() == null || original.getEndTime() == null) {
            log.error("repeatBooking[2]: original booking has no start or end time");
            return Optional.empty();
        }
        Duration duration = Duration.between(original.getStartTime(), original.getEndTime());
        LocalDateTime newEnd = newStart.plus(duration);
        log.debug("repeatBooking[3]: duration = " + duration.toMinutes() + " min, newEnd = " + newEnd);
        Optional<Booking> result = createBooking(bookings, original.getClient(), original.getRoom(),
                newStart, newEnd, original.getAttendeesCount(), now);
        if (result.isPresent()) {
            log.info("repeatBooking[4]: booking " + original.getId() + " repeated as booking " + result.get().getId());
        } else {
            log.warn("repeatBooking[5]: booking " + original.getId() + " was not repeated");
        }
        return result;
    }

    public Optional<Booking> changeBooking(List<Booking> bookings, Booking booking,
                                           LocalDateTime newStart, LocalDateTime newEnd, LocalDateTime now) {
        log.debug("changeBooking[0]: start, bookingId = " + (booking == null ? null : booking.getId())
                + ", newStart = " + newStart + ", newEnd = " + newEnd + ", now = " + now);
        if (bookings == null || booking == null || booking.getRoom() == null) {
            log.error("changeBooking[1]: bookings, booking or booking room is null");
            return Optional.empty();
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            log.warn("changeBooking[2]: only PENDING (unpaid) booking can be changed, current status = " + booking.getStatus());
            return Optional.empty();
        }
        if (booking.getRoom().getStatus() != RoomStatus.AVAILABLE) {
            log.warn("changeBooking[7]: room has status " + booking.getRoom().getStatus() + ", booking cannot be changed");
            return Optional.empty();
        }
        if (!checkTime(bookings, booking.getRoom(), newStart, newEnd, now, booking)) {
            log.warn("changeBooking[3]: time check failed, booking is not changed");
            return Optional.empty();
        }
        BigDecimal totalPrice = calculateTotalPrice(booking.getRoom(), newStart, newEnd);
        if (totalPrice.signum() <= 0) {
            log.error("changeBooking[8]: price must be > 0, got " + totalPrice);
            return Optional.empty();
        }
        log.debug("changeBooking[4]: old values: start = " + booking.getStartTime() + ", end = " + booking.getEndTime()
                + ", totalPrice = " + booking.getTotalPrice());
        booking.setStartTime(newStart);
        booking.setEndTime(newEnd);
        booking.setTotalPrice(totalPrice);
        log.debug("changeBooking[5]: new values: start = " + booking.getStartTime() + ", end = " + booking.getEndTime()
                + ", totalPrice = " + booking.getTotalPrice());
        log.info("changeBooking[6]: booking changed, id = " + booking.getId());
        return Optional.of(booking);
    }

    public Optional<Booking> extendBooking(List<Booking> bookings, Booking booking, int extraHours, LocalDateTime now) {
        log.debug("extendBooking[0]: start, bookingId = " + (booking == null ? null : booking.getId())
                + ", extraHours = " + extraHours + ", now = " + now);
        if (booking == null || booking.getStartTime() == null || booking.getEndTime() == null) {
            log.error("extendBooking[1]: booking or its time is null");
            return Optional.empty();
        }
        if (extraHours <= 0) {
            log.error("extendBooking[2]: extraHours must be > 0, got " + extraHours);
            return Optional.empty();
        }
        LocalDateTime newEnd = booking.getEndTime().plusHours(extraHours);
        log.debug("extendBooking[3]: newEnd = " + newEnd);
        Optional<Booking> result = changeBooking(bookings, booking, booking.getStartTime(), newEnd, now);
        log.debug("extendBooking[4]: finished, extended = " + result.isPresent());
        return result;
    }

    public Optional<Booking> cancelBooking(Booking booking, String reason, LocalDateTime now) {
        log.debug("cancelBooking[0]: start, bookingId = " + (booking == null ? null : booking.getId())
                + ", reason = " + reason + ", now = " + now);
        if (booking == null || now == null) {
            log.error("cancelBooking[1]: booking or now is null");
            return Optional.empty();
        }
        if (!isActive(booking)) {
            log.warn("cancelBooking[2]: booking with status " + booking.getStatus() + " cannot be cancelled");
            return Optional.empty();
        }
        if (booking.getStartTime() != null && !now.isBefore(booking.getStartTime())) {
            log.warn("cancelBooking[3]: booking has already started at " + booking.getStartTime());
            return Optional.empty();
        }
        if (reason == null || reason.isBlank()) {
            log.warn("cancelBooking[4]: cancellation reason is empty");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(now);
        booking.setCancellationReason(reason);
        log.info("cancelBooking[5]: booking cancelled, id = " + booking.getId());
        if (booking.getPayment() != null && booking.getPayment().getStatus() == PaymentStatus.PAID) {
            log.info("cancelBooking[6]: booking " + booking.getId() + " was paid, refund can be requested");
        }
        return Optional.of(booking);
    }

    public Optional<Booking> completeBooking(Booking booking, LocalDateTime now) {
        log.debug("completeBooking[0]: start, bookingId = " + (booking == null ? null : booking.getId()) + ", now = " + now);
        if (booking == null || now == null || booking.getEndTime() == null) {
            log.error("completeBooking[1]: booking, its end time or now is null");
            return Optional.empty();
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED || now.isBefore(booking.getEndTime())) {
            log.debug("completeBooking[2]: booking " + booking.getId() + " is not paid or is not finished yet");
            return Optional.empty();
        }
        booking.setStatus(BookingStatus.COMPLETED);
        log.info("completeBooking[3]: booking completed, id = " + booking.getId());
        return Optional.of(booking);
    }

    private boolean checkTime(List<Booking> bookings, Room room, LocalDateTime start, LocalDateTime end,
                              LocalDateTime now, Booking ignored) {
        log.debug("checkTime[0]: roomId = " + room.getId() + ", start = " + start + ", end = " + end + ", now = " + now);
        if (start == null || end == null || now == null) {
            log.error("checkTime[1]: start, end or now is null");
            return false;
        }
        if (!start.isBefore(end)) {
            log.error("checkTime[2]: start " + start + " is not before end " + end);
            return false;
        }
        if (start.isBefore(now)) {
            log.warn("checkTime[3]: start " + start + " is in the past, now = " + now);
            return false;
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            log.warn("checkTime[4]: booking must start and end on the same day");
            return false;
        }
        if (!fitsAvailabilitySlot(room, start, end)) {
            log.warn("checkTime[5]: time is outside of room availability slots");
            return false;
        }
        List<Booking> conflicts = CollectionUtils.filter(bookings,
                other -> !isSameBooking(other, ignored) && occupiesRoom(other, room, start, end));
        if (!conflicts.isEmpty()) {
            String conflictIds = conflicts.stream()
                    .map(other -> String.valueOf(other.getId()))
                    .collect(Collectors.joining(", "));
            log.warn("checkTime[6]: time overlaps with bookings [" + conflictIds + "]");
            return false;
        }
        log.debug("checkTime[7]: time is free");
        return true;
    }

    private boolean fitsAvailabilitySlot(Room room, LocalDateTime start, LocalDateTime end) {
        if (room.getSlots() == null || room.getSlots().isEmpty()) {
            log.warn("fitsAvailabilitySlot[1]: room " + room.getId() + " has no availability slots");
            return false;
        }
        DayOfWeek day = start.getDayOfWeek();
        LocalTime from = start.toLocalTime();
        LocalTime to = end.toLocalTime();
        boolean result = room.getSlots().stream().anyMatch(slot -> isOpen(slot, day, from, to));
        log.debug("fitsAvailabilitySlot[2]: day = " + day + ", from = " + from + ", to = " + to + ", fits = " + result);
        return result;
    }

    private boolean isOpen(AvailabilitySlot slot, DayOfWeek day, LocalTime from, LocalTime to) {
        return slot != null && slot.isActive() && slot.getDayOfWeek() == day
                && slot.getOpenTime() != null && slot.getCloseTime() != null
                && !from.isBefore(slot.getOpenTime())
                && !to.isAfter(slot.getCloseTime());
    }

    private boolean occupiesRoom(Booking other, Room room, LocalDateTime start, LocalDateTime end) {
        return isSameRoom(other.getRoom(), room) && isActive(other) && overlaps(other, start, end);
    }

    private boolean isSameBooking(Booking first, Booking second) {
        return first == second || (second != null && first.getId() != null && first.getId().equals(second.getId()));
    }

    private boolean overlaps(Booking other, LocalDateTime start, LocalDateTime end) {
        return other.getStartTime() != null && other.getEndTime() != null
                && start.isBefore(other.getEndTime())
                && other.getStartTime().isBefore(end);
    }

    static boolean isActive(Booking booking) {
        return booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED;
    }

    private boolean isSameRoom(Room first, Room second) {
        return first != null && second != null
                && (first == second || (first.getId() != null && first.getId().equals(second.getId())));
    }

    private BigDecimal calculateTotalPrice(Room room, LocalDateTime start, LocalDateTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        BigDecimal result = MoneyUtils.calculatePrice(room.getHourlyRate(), minutes);
        log.debug("calculateTotalPrice[0]: minutes = " + minutes + ", hourlyRate = " + room.getHourlyRate() + ", price = " + result);
        return result;
    }
}