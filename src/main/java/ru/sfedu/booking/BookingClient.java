package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import org.apache.log4j.Logger;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.service.BookingService;
import ru.sfedu.booking.service.HistoryService;
import ru.sfedu.booking.service.PaymentService;
import ru.sfedu.booking.service.PromoCodeService;
import ru.sfedu.booking.service.ReviewService;
import ru.sfedu.booking.service.RoomService;
import ru.sfedu.booking.service.StatisticsService;

public class BookingClient {

    private static final Logger log = Logger.getLogger(BookingClient.class);

    private final RoomService roomService = new RoomService();
    private final BookingService bookingService = new BookingService();
    private final PaymentService paymentService = new PaymentService();
    private final PromoCodeService promoCodeService = new PromoCodeService();
    private final HistoryService historyService = new HistoryService();
    private final StatisticsService statisticsService = new StatisticsService();
    private final ReviewService reviewService = new ReviewService();

    public BookingClient() {
        log.debug("BookingClient[0]: starting application.........");
    }

    public void logBasicSystemInfo() {
        log.info("Launching the application...");
        log.info(
                "Operating System: " + System.getProperty("os.name") + " "
                        + System.getProperty("os.version")
        );
        log.info("JRE: " + System.getProperty("java.version"));
        log.info("Java Launched From: " + System.getProperty("java.home"));
        log.info("Class Path: " + System.getProperty("java.class.path"));
        log.info("Library Path: " + System.getProperty("java.library.path"));
        log.info("User Home Directory: " + System.getProperty("user.home"));
        log.info("User Working Directory: " + System.getProperty("user.dir"));
        log.info("Test INFO logging.");
    }

    public List<Room> getAvailableRooms(List<Room> rooms) {
        log.debug("BookingClient.getAvailableRooms: call RoomService");
        return roomService.getAvailableRooms(rooms);
    }

    public List<Room> filterRooms(List<Room> rooms, Predicate<Room> condition) {
        log.debug("BookingClient.filterRooms: call RoomService");
        return roomService.filterRooms(rooms, condition);
    }

    public List<Room> sortRooms(List<Room> rooms, Comparator<Room> comparator) {
        log.debug("BookingClient.sortRooms: call RoomService");
        return roomService.sortRooms(rooms, comparator);
    }

    public Optional<Room> getRoomInfo(List<Room> rooms, Long roomId) {
        log.debug("BookingClient.getRoomInfo: call RoomService, roomId = " + roomId);
        return roomService.getRoomInfo(rooms, roomId);
    }

    public Optional<Room> addRoom(List<Room> rooms, Room room, LocalDateTime now) {
        log.debug("BookingClient.addRoom: call RoomService");
        return roomService.addRoom(rooms, room, now);
    }

    public Optional<Room> updateRoom(List<Room> rooms, Room changes) {
        log.debug("BookingClient.updateRoom: call RoomService");
        return roomService.updateRoom(rooms, changes);
    }

    public boolean deleteRoom(List<Room> rooms, List<Booking> bookings, Long roomId) {
        log.debug("BookingClient.deleteRoom: call RoomService, roomId = " + roomId);
        return roomService.deleteRoom(rooms, bookings, roomId);
    }

    public Optional<Booking> createBooking(List<Booking> bookings, Client client, Room room,
                                           LocalDateTime start, LocalDateTime end,
                                           int attendeesCount, LocalDateTime now) {
        log.debug("BookingClient.createBooking: call BookingService");
        return bookingService.createBooking(bookings, client, room, start, end, attendeesCount, now);
    }

    public Optional<Booking> repeatBooking(List<Booking> bookings, Booking original,
                                           LocalDateTime newStart, LocalDateTime now) {
        log.debug("BookingClient.repeatBooking: call BookingService");
        return bookingService.repeatBooking(bookings, original, newStart, now);
    }

    public Optional<Booking> changeBooking(List<Booking> bookings, Booking booking,
                                           LocalDateTime newStart, LocalDateTime newEnd, LocalDateTime now) {
        log.debug("BookingClient.changeBooking: call BookingService");
        return bookingService.changeBooking(bookings, booking, newStart, newEnd, now);
    }

    public Optional<Booking> extendBooking(List<Booking> bookings, Booking booking, int extraHours, LocalDateTime now) {
        log.debug("BookingClient.extendBooking: call BookingService");
        return bookingService.extendBooking(bookings, booking, extraHours, now);
    }

    public Optional<Booking> cancelBooking(Booking booking, String reason, LocalDateTime now) {
        log.debug("BookingClient.cancelBooking: call BookingService");
        return bookingService.cancelBooking(booking, reason, now);
    }

    public Optional<PaymentMethod> choosePaymentMethod(Client client, PaymentMethod requestedMethod) {
        log.debug("BookingClient.choosePaymentMethod: call PaymentService");
        return paymentService.choosePaymentMethod(client, requestedMethod);
    }

    public Optional<BigDecimal> applyPromoCode(BigDecimal amount, PromoCode promoCode, LocalDate date) {
        log.debug("BookingClient.applyPromoCode: call PaymentService");
        return paymentService.applyPromoCode(amount, promoCode, date);
    }

    public Optional<Payment> payBooking(List<Payment> payments, Booking booking, PaymentMethod method,
                                        PromoCode promoCode, LocalDateTime now) {
        log.debug("BookingClient.payBooking: call PaymentService");
        return paymentService.payBooking(payments, booking, method, promoCode, now);
    }

    public Optional<Refund> refundPayment(Booking booking, String reason, LocalDateTime now) {
        log.debug("BookingClient.refundPayment: call PaymentService");
        return paymentService.refundPayment(booking, reason, now);
    }

    public Optional<PromoCode> createPromoCode(List<PromoCode> promoCodes, String code, int discountPercent,
                                               LocalDate validFrom, LocalDate validTo) {
        log.debug("BookingClient.createPromoCode: call PromoCodeService");
        return promoCodeService.createPromoCode(promoCodes, code, discountPercent, validFrom, validTo);
    }

    public Optional<PromoCode> deactivatePromoCode(List<PromoCode> promoCodes, String code) {
        log.debug("BookingClient.deactivatePromoCode: call PromoCodeService");
        return promoCodeService.deactivatePromoCode(promoCodes, code);
    }

    public List<Booking> getBookingHistory(List<Booking> bookings, Client client) {
        log.debug("BookingClient.getBookingHistory: call HistoryService");
        return historyService.getBookingHistory(bookings, client);
    }

    public List<Booking> filterHistoryByDates(List<Booking> history, LocalDate from, LocalDate to) {
        log.debug("BookingClient.filterHistoryByDates: call HistoryService");
        return historyService.filterHistoryByDates(history, from, to);
    }

    public List<Booking> filterHistoryByStatus(List<Booking> history, BookingStatus status) {
        log.debug("BookingClient.filterHistoryByStatus: call HistoryService");
        return historyService.filterHistoryByStatus(history, status);
    }

    public Optional<String> getBookingDetails(List<Booking> bookings, Long bookingId) {
        log.debug("BookingClient.getBookingDetails: call HistoryService");
        return historyService.getBookingDetails(bookings, bookingId);
    }

    public List<String> exportHistoryToCsv(List<Booking> history) {
        log.debug("BookingClient.exportHistoryToCsv: call HistoryService");
        return historyService.exportHistoryToCsv(history);
    }

    public Map<String, Long> getRoomStatistics(List<Booking> bookings) {
        log.debug("BookingClient.getRoomStatistics: call StatisticsService");
        return statisticsService.getRoomStatistics(bookings);
    }

    public Map<LocalDate, Long> getDateStatistics(List<Booking> bookings) {
        log.debug("BookingClient.getDateStatistics: call StatisticsService");
        return statisticsService.getDateStatistics(bookings);
    }

    public Map<PaymentMethod, BigDecimal> getPaymentStatistics(List<Payment> payments) {
        log.debug("BookingClient.getPaymentStatistics: call StatisticsService");
        return statisticsService.getPaymentStatistics(payments);
    }

    public Optional<Review> leaveReview(Booking booking, int rating, String comment, LocalDateTime now) {
        log.debug("BookingClient.leaveReview: call ReviewService");
        return reviewService.leaveReview(booking, rating, comment, now);
    }

    public List<Review> getRoomReviews(List<Booking> bookings, Long roomId) {
        log.debug("BookingClient.getRoomReviews: call ReviewService");
        return reviewService.getRoomReviews(bookings, roomId);
    }

    public Optional<BigDecimal> getAverageRating(List<Booking> bookings, Long roomId) {
        log.debug("BookingClient.getAverageRating: call ReviewService");
        return reviewService.getAverageRating(bookings, roomId);
    }
}