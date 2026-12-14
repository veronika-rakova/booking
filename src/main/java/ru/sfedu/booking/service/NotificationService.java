package ru.sfedu.booking.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.notifications.NotificationType;

/**
 * Составляет уведомления клиенту о событиях с его бронированием.
 */
public class NotificationService {

    private static final Logger log = Logger.getLogger(NotificationService.class);

    private static final int REMINDER_HOURS = 24;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern(Constants.MESSAGE_DATE_FORMAT);

    /**
     * Создаёт уведомление, текст которого зависит от типа события.
     *
     * @param type    тип события
     * @param booking бронирование, о котором идёт речь
     * @param now     время события
     * @return непрочитанное уведомление для клиента
     */
    public Notification createNotification(NotificationType type, Booking booking, LocalDateTime now) {
        Notification notification = new Notification();
        notification.setType(type);
        notification.setMessage(message(type, booking));
        notification.setUser(booking.getClient());
        notification.setCreatedAt(now);
        notification.setSentAt(now);
        log.info("createNotification[0]: type = " + type + ", bookingId = " + booking.getId());
        return notification;
    }

    /**
     * Проверяет, пора ли напомнить о бронировании: оно оплачено и начнётся в ближайшие сутки.
     *
     * @param booking бронирование
     * @param now     текущее время
     * @return true, если напоминание нужно
     */
    public boolean needsReminder(Booking booking, LocalDateTime now) {
        return booking.getStatus() == BookingStatus.CONFIRMED
                && booking.getStartTime().isAfter(now)
                && !booking.getStartTime().isAfter(now.plusHours(REMINDER_HOURS));
    }

    private String message(NotificationType type, Booking booking) {
        String room = booking.getRoom().getName();
        String start = booking.getStartTime().format(FORMATTER);
        return switch (type) {
            case BOOKING_CONFIRMED -> String.format(Constants.MESSAGE_BOOKING_CONFIRMED, booking.getId(), room, start);
            case BOOKING_CANCELLED -> String.format(Constants.MESSAGE_BOOKING_CANCELLED, booking.getId(), room, start);
            case BOOKING_REMINDER -> String.format(Constants.MESSAGE_BOOKING_REMINDER, booking.getId(), room, start);
            case PAYMENT_RECEIVED -> String.format(Constants.MESSAGE_PAYMENT_RECEIVED, booking.getId(),
                    booking.getPayment().getAmount());
            case PAYMENT_FAILED -> String.format(Constants.MESSAGE_PAYMENT_FAILED, booking.getId());
        };
    }
}