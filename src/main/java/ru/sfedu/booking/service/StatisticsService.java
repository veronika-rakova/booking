package ru.sfedu.booking.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PaymentStatus;
import ru.sfedu.booking.utils.CollectionUtils;

public class StatisticsService {

    private static final Logger log = Logger.getLogger(StatisticsService.class);

    public Map<String, Long> getRoomStatistics(List<Booking> bookings) {
        log.debug("getRoomStatistics[0]: start");
        List<Booking> counted = CollectionUtils.filter(bookings,
                booking -> booking.getStatus() != BookingStatus.CANCELLED && booking.getRoom() != null);
        log.debug("getRoomStatistics[1]: not cancelled bookings = " + counted.size());
        Map<String, Long> result = CollectionUtils.countBy(counted, booking -> booking.getRoom().getName());
        result.forEach((room, count) -> log.debug("getRoomStatistics[2]: room = " + room + ", bookings = " + count));
        log.info("getRoomStatistics[3]: statistics built for " + result.size() + " rooms");
        return result;
    }

    public Map<LocalDate, Long> getDateStatistics(List<Booking> bookings) {
        log.debug("getDateStatistics[0]: start");
        List<Booking> counted = CollectionUtils.filter(bookings,
                booking -> booking.getStatus() != BookingStatus.CANCELLED && booking.getStartTime() != null);
        log.debug("getDateStatistics[1]: not cancelled bookings = " + counted.size());
        Map<LocalDate, Long> result = CollectionUtils.countBy(counted, booking -> booking.getStartTime().toLocalDate());
        result.forEach((date, count) -> log.debug("getDateStatistics[2]: date = " + date + ", bookings = " + count));
        log.info("getDateStatistics[3]: statistics built for " + result.size() + " dates");
        return result;
    }

    public Map<PaymentMethod, BigDecimal> getPaymentStatistics(List<Payment> payments) {
        log.debug("getPaymentStatistics[0]: start");
        List<Payment> paid = CollectionUtils.filter(payments, payment -> payment.getStatus() == PaymentStatus.PAID);
        log.debug("getPaymentStatistics[1]: paid payments = " + paid.size());
        Map<PaymentMethod, BigDecimal> result = CollectionUtils.sumBy(paid, Payment::getMethod, Payment::getAmount);
        result.forEach((method, sum) -> log.debug("getPaymentStatistics[2]: method = " + method + ", sum = " + sum));
        log.info("getPaymentStatistics[3]: statistics built for " + result.size() + " payment methods");
        return result;
    }
}