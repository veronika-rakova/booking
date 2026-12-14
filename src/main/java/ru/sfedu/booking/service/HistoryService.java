package ru.sfedu.booking.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.apache.log4j.Logger;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.utils.CollectionUtils;

public class HistoryService {

    private static final Logger log = Logger.getLogger(HistoryService.class);

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String CSV_SEPARATOR = ";";
    private static final String CSV_HEADER = "id;room;start;end;totalPrice;status;paymentStatus";

    public List<Booking> getBookingHistory(List<Booking> bookings, Client client) {
        log.debug("getBookingHistory[0]: start, clientId = " + (client == null ? null : client.getId()));
        if (client == null) {
            log.error("getBookingHistory[1]: client is null");
            return new ArrayList<>();
        }
        List<Booking> own = CollectionUtils.filter(bookings, booking -> isSameClient(booking.getClient(), client));
        log.debug("getBookingHistory[2]: client bookings count = " + own.size());
        List<Booking> result = CollectionUtils.sort(own, Comparator.comparing(Booking::getStartTime,
                Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())));
        log.info("getBookingHistory[3]: history of client " + client.getId() + " contains " + result.size() + " bookings");
        return result;
    }

    public List<Booking> filterHistoryByDates(List<Booking> history, LocalDate from, LocalDate to) {
        log.debug("filterHistoryByDates[0]: start, from = " + from + ", to = " + to);
        if (from == null || to == null) {
            log.error("filterHistoryByDates[1]: from or to is null");
            return new ArrayList<>();
        }
        if (from.isAfter(to)) {
            log.error("filterHistoryByDates[2]: from " + from + " is after to " + to);
            return new ArrayList<>();
        }
        List<Booking> result = CollectionUtils.filter(history, booking -> booking.getStartTime() != null
                && !booking.getStartTime().toLocalDate().isBefore(from)
                && !booking.getStartTime().toLocalDate().isAfter(to));
        log.debug("filterHistoryByDates[3]: result size = " + result.size());
        return result;
    }

    public List<Booking> filterHistoryByStatus(List<Booking> history, BookingStatus status) {
        log.debug("filterHistoryByStatus[0]: start, status = " + status);
        if (status == null) {
            log.error("filterHistoryByStatus[1]: status is null");
            return new ArrayList<>();
        }
        List<Booking> result = CollectionUtils.filter(history, booking -> booking.getStatus() == status);
        log.debug("filterHistoryByStatus[2]: result size = " + result.size());
        return result;
    }

    public Optional<String> getBookingDetails(List<Booking> bookings, Long bookingId) {
        log.debug("getBookingDetails[0]: start, bookingId = " + bookingId);
        if (bookingId == null) {
            log.error("getBookingDetails[1]: bookingId is null");
            return Optional.empty();
        }
        Optional<Booking> found = CollectionUtils.findFirst(bookings, booking -> bookingId.equals(booking.getId()));
        if (found.isEmpty()) {
            log.warn("getBookingDetails[2]: booking " + bookingId + " not found");
            return Optional.empty();
        }
        Booking booking = found.get();
        String details = "Booking #" + booking.getId()
                + ", room = " + (booking.getRoom() == null ? "-" : booking.getRoom().getName())
                + ", start = " + format(booking.getStartTime())
                + ", end = " + format(booking.getEndTime())
                + ", attendees = " + booking.getAttendeesCount()
                + ", totalPrice = " + booking.getTotalPrice()
                + ", status = " + booking.getStatus()
                + ", payment = " + (booking.getPayment() == null ? "-" : booking.getPayment().getStatus())
                + ", review = " + (booking.getReview() == null ? "-" : String.valueOf(booking.getReview().getRating()))
                + ", cancellationReason = " + (booking.getCancellationReason() == null ? "-" : booking.getCancellationReason());
        log.debug("getBookingDetails[3]: details = " + details);
        return Optional.of(details);
    }

    public List<String> exportHistoryToCsv(List<Booking> history) {
        log.debug("exportHistoryToCsv[0]: start");
        if (history == null) {
            log.error("exportHistoryToCsv[1]: history is null");
            return new ArrayList<>();
        }
        List<String> lines = new ArrayList<>();
        lines.add(CSV_HEADER);
        if (history.isEmpty()) {
            log.warn("exportHistoryToCsv[2]: history is empty, only header is exported");
            return lines;
        }
        for (Booking booking : history) {
            if (booking == null) {
                log.warn("exportHistoryToCsv[3]: null booking skipped");
                continue;
            }
            String line = String.join(CSV_SEPARATOR,
                    csv(booking.getId()),
                    csv(booking.getRoom() == null ? null : booking.getRoom().getName()),
                    csv(format(booking.getStartTime())),
                    csv(format(booking.getEndTime())),
                    csv(booking.getTotalPrice()),
                    csv(booking.getStatus()),
                    csv(booking.getPayment() == null ? null : booking.getPayment().getStatus()));
            log.debug("exportHistoryToCsv[4]: line = " + line);
            lines.add(line);
        }
        log.info("exportHistoryToCsv[5]: exported " + (lines.size() - 1) + " bookings");
        return lines;
    }

    public boolean exportHistoryToFile(List<Booking> history, String path) {
        log.debug("exportHistoryToFile[0]: start, path = " + path);
        if (history == null || path == null || path.isBlank()) {
            log.error("exportHistoryToFile[1]: history or path is empty");
            return false;
        }
        try {
            Path file = Paths.get(path).toAbsolutePath();
            if (file.getParent() == null) {
                log.error("exportHistoryToFile[4]: path is not a file: " + path);
                return false;
            }
            Files.createDirectories(file.getParent());
            Files.write(file, exportHistoryToCsv(history), StandardCharsets.UTF_8);
            log.info("exportHistoryToFile[2]: history is written to " + file);
            return true;
        } catch (IOException | InvalidPathException e) {
            log.error("exportHistoryToFile[3]: cannot write history to " + path + ": " + e.getMessage());
            return false;
        }
    }

    private boolean isSameClient(Client first, Client second) {
        return first != null && second != null
                && (first == second || (first.getId() != null && first.getId().equals(second.getId())));
    }

    private String format(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(FORMATTER);
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.contains(CSV_SEPARATOR) || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}