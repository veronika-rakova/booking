package ru.sfedu.booking.utils;

import java.math.BigDecimal;
import java.util.regex.Pattern;

import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;

/**
 * Простые проверки значений полей. Ими пользуются и сервисы, и общий CRUD, поэтому правило записано один раз.
 */
public final class EntityRules {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final int MIN_RATING = 1;
    private static final int MAX_RATING = 5;
    private static final int MIN_PERCENT = 1;
    private static final int MAX_PERCENT = 100;

    private EntityRules() {
    }

    public static boolean isFilled(String text) {
        return text != null && !text.isBlank();
    }

    public static boolean isNotNegative(BigDecimal amount) {
        return amount != null && amount.signum() >= 0;
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL.matcher(email).matches();
    }

    public static boolean isValidRating(int rating) {
        return rating >= MIN_RATING && rating <= MAX_RATING;
    }

    public static boolean isValidPercent(int percent) {
        return percent >= MIN_PERCENT && percent <= MAX_PERCENT;
    }

    public static boolean isValidRoom(Room room) {
        return isFilled(room.getName())
                && room.getCapacity() > 0
                && room.getHourlyRate() != null
                && MoneyUtils.round(room.getHourlyRate()).signum() > 0
                && room.getAreaSqm() >= 0;
    }

    public static boolean isValidSlot(AvailabilitySlot slot) {
        return slot.getDayOfWeek() != null
                && slot.getOpenTime() != null
                && slot.getCloseTime() != null
                && slot.getOpenTime().isBefore(slot.getCloseTime());
    }

    public static boolean isValidRefund(Refund refund) {
        BigDecimal amount = refund.getAmount();
        if (amount == null || amount.signum() <= 0) {
            return false;
        }
        Payment payment = refund.getPayment();
        return payment == null || payment.getAmount() == null || amount.compareTo(payment.getAmount()) <= 0;
    }
}