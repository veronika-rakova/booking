package ru.sfedu.booking.dataprovider;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.rooms.RoomStatus;

public final class RoomFields {

    private static final Logger log = Logger.getLogger(RoomFields.class);

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern(Constants.DATE_TIME_FORMAT);

    private RoomFields() {
    }

    public static String format(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return ((BigDecimal) value).toPlainString();
        }
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(FORMATTER);
        }
        if (value instanceof RoomStatus) {
            return ((RoomStatus) value).name();
        }
        return String.valueOf(value);
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isBlank();
    }

    private static DataSourceException wrongValue(int record, String field, String value, Exception cause) {
        String message = String.format(Constants.ERROR_RECORD_VALUE, record, field, value);
        log.error("wrongValue[0]: " + message);
        return cause == null ? new DataSourceException(message) : new DataSourceException(message, cause);
    }

    public static String parseText(String value) {
        return isEmpty(value) ? null : value;
    }

    public static Long parseLong(String value, int record, String field) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw wrongValue(record, field, value, e);
        }
    }

    public static int parseInt(String value, int record, String field) {
        try {
            return Integer.parseInt(value == null ? null : value.trim());
        } catch (NumberFormatException e) {
            throw wrongValue(record, field, value, e);
        }
    }

    public static double parseDouble(String value, int record, String field) {
        if (isEmpty(value)) {
            throw wrongValue(record, field, value, null);
        }
        try {
            double result = Double.parseDouble(value.trim());
            if (Double.isFinite(result)) {
                return result;
            }
            throw new NumberFormatException(value);
        } catch (NumberFormatException e) {
            throw wrongValue(record, field, value, e);
        }
    }

    public static BigDecimal parseDecimal(String value, int record, String field) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw wrongValue(record, field, value, e);
        }
    }

    public static boolean parseBoolean(String value, int record, String field) {
        String text = value == null ? null : value.trim();
        if (Constants.BOOLEAN_TRUE.equals(text)) {
            return true;
        }
        if (Constants.BOOLEAN_FALSE.equals(text)) {
            return false;
        }
        throw wrongValue(record, field, value, null);
    }

    public static RoomStatus parseStatus(String value, int record, String field) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return RoomStatus.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw wrongValue(record, field, value, e);
        }
    }

    public static LocalDateTime parseDateTime(String value, int record, String field) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.trim(), FORMATTER);
        } catch (DateTimeParseException e) {
            throw wrongValue(record, field, value, e);
        }
    }
}