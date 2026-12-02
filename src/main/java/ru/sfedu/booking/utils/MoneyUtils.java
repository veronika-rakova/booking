package ru.sfedu.booking.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.apache.log4j.Logger;

public final class MoneyUtils {

    private static final Logger log = Logger.getLogger(MoneyUtils.class);

    public static final int SCALE = 2;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal MINUTES_IN_HOUR = BigDecimal.valueOf(60);

    private MoneyUtils() {
    }

    public static BigDecimal round(BigDecimal value) {
        log.debug("round[0]: value = " + value);
        if (value == null) {
            log.warn("round[1]: value is null, using 0.00");
            return BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal result = value.setScale(SCALE, RoundingMode.HALF_UP);
        log.debug("round[2]: result = " + result);
        return result;
    }

    public static BigDecimal calculatePrice(BigDecimal hourlyRate, long minutes) {
        log.debug("calculatePrice[0]: hourlyRate = " + hourlyRate + ", minutes = " + minutes);
        if (hourlyRate == null || minutes <= 0) {
            log.error("calculatePrice[1]: hourlyRate is null or minutes <= 0, returning 0.00");
            return round(BigDecimal.ZERO);
        }
        BigDecimal result = hourlyRate
                .multiply(BigDecimal.valueOf(minutes))
                .divide(MINUTES_IN_HOUR, SCALE, RoundingMode.HALF_UP);
        log.debug("calculatePrice[2]: result = " + result);
        return result;
    }

    public static BigDecimal applyDiscount(BigDecimal amount, int discountPercent) {
        log.debug("applyDiscount[0]: amount = " + amount + ", discountPercent = " + discountPercent);
        if (amount == null) {
            log.error("applyDiscount[1]: amount is null, returning 0.00");
            return round(BigDecimal.ZERO);
        }
        if (discountPercent < 0 || discountPercent > 100) {
            log.error("applyDiscount[2]: discountPercent " + discountPercent + " is out of range 0..100, no discount");
            return round(amount);
        }
        BigDecimal result = amount
                .multiply(BigDecimal.valueOf(100L - discountPercent))
                .divide(HUNDRED, SCALE, RoundingMode.HALF_UP);
        log.debug("applyDiscount[3]: result = " + result);
        return result;
    }
}