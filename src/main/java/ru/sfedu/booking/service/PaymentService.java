package ru.sfedu.booking.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PaymentStatus;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.utils.CollectionUtils;
import ru.sfedu.booking.utils.EntityRules;
import ru.sfedu.booking.utils.MoneyUtils;

public class PaymentService {

    private static final Logger log = Logger.getLogger(PaymentService.class);

    public Optional<PaymentMethod> choosePaymentMethod(Client client, PaymentMethod requestedMethod) {
        log.debug("choosePaymentMethod[0]: start, clientId = " + (client == null ? null : client.getId())
                + ", requestedMethod = " + requestedMethod);
        if (requestedMethod != null) {
            log.info("choosePaymentMethod[1]: chosen requested method " + requestedMethod);
            return Optional.of(requestedMethod);
        }
        if (client != null && client.getPreferredPaymentMethod() != null) {
            log.info("choosePaymentMethod[2]: chosen client preferred method " + client.getPreferredPaymentMethod());
            return Optional.of(client.getPreferredPaymentMethod());
        }
        log.warn("choosePaymentMethod[3]: no requested method and no preferred method");
        return Optional.empty();
    }

    public Optional<BigDecimal> applyPromoCode(BigDecimal amount, PromoCode promoCode, LocalDate date) {
        log.debug("applyPromoCode[0]: start, amount = " + amount + ", code = "
                + (promoCode == null ? null : promoCode.getCode()) + ", date = " + date);
        if (amount == null || promoCode == null || date == null) {
            log.error("applyPromoCode[1]: amount, promoCode or date is null");
            return Optional.empty();
        }
        if (amount.signum() <= 0) {
            log.error("applyPromoCode[2]: amount must be > 0, got " + amount);
            return Optional.empty();
        }
        if (!isPromoCodeValid(promoCode, date)) {
            log.warn("applyPromoCode[3]: promo code " + promoCode.getCode() + " cannot be applied");
            return Optional.empty();
        }
        BigDecimal result = MoneyUtils.applyDiscount(amount, promoCode.getDiscountPercent());
        log.info("applyPromoCode[4]: promo code " + promoCode.getCode() + " applied, " + amount + " -> " + result);
        return Optional.of(result);
    }

    public Optional<Payment> payBooking(List<Payment> payments, Booking booking, PaymentMethod method,
                                        PromoCode promoCode, LocalDateTime now) {
        log.debug("payBooking[0]: start, bookingId = " + (booking == null ? null : booking.getId())
                + ", method = " + method + ", code = " + (promoCode == null ? null : promoCode.getCode()) + ", now = " + now);
        if (payments == null || booking == null || method == null || now == null) {
            log.error("payBooking[1]: payments, booking, method or now is null");
            return Optional.empty();
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            log.warn("payBooking[2]: only PENDING booking can be paid, current status = " + booking.getStatus());
            return Optional.empty();
        }
        if (booking.getPayment() != null && booking.getPayment().getStatus() == PaymentStatus.PAID) {
            log.warn("payBooking[3]: booking " + booking.getId() + " is already paid");
            return Optional.empty();
        }
        if (booking.getStartTime() != null && !now.isBefore(booking.getStartTime())) {
            log.warn("payBooking[10]: booking has already started at " + booking.getStartTime() + ", payment is not made");
            return Optional.empty();
        }
        BigDecimal amount = MoneyUtils.round(booking.getTotalPrice());
        log.debug("payBooking[4]: amount without discount = " + amount);
        if (promoCode != null) {
            Optional<BigDecimal> discounted = applyPromoCode(amount, promoCode, now.toLocalDate());
            if (discounted.isEmpty()) {
                log.warn("payBooking[5]: promo code is not applicable, payment is not made");
                return Optional.empty();
            }
            amount = discounted.get();
            log.debug("payBooking[6]: amount with discount = " + amount);
        }
        Payment payment = new Payment();
        payment.setId(CollectionUtils.nextId(payments, Payment::getId));
        payment.setAmount(amount);
        payment.setMethod(method);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(now);
        payment.setTransactionId(UUID.randomUUID().toString());
        payment.setBooking(booking);
        payment.setPromoCode(promoCode);
        log.debug("payBooking[7]: payment prepared, id = " + payment.getId() + ", transactionId = " + payment.getTransactionId());
        Invoice invoice = new Invoice();
        invoice.setId(payment.getId());
        invoice.setNumber(Constants.INVOICE_NUMBER_PREFIX + payment.getId());
        invoice.setIssuedAt(now);
        invoice.setDueAt(booking.getStartTime());
        invoice.setTotalAmount(amount);
        invoice.setPaid(true);
        invoice.setPayment(payment);
        payment.setInvoice(invoice);
        log.debug("payBooking[8]: invoice prepared, number = " + invoice.getNumber());
        booking.setPayment(payment);
        booking.setStatus(BookingStatus.CONFIRMED);
        payments.add(payment);
        log.info("payBooking[9]: booking " + booking.getId() + " paid, amount = " + amount + ", method = " + method
                + ", booking status = " + booking.getStatus());
        return Optional.of(payment);
    }

    public Optional<Refund> refundPayment(Booking booking, String reason, LocalDateTime now) {
        log.debug("refundPayment[0]: start, bookingId = " + (booking == null ? null : booking.getId())
                + ", reason = " + reason + ", now = " + now);
        if (booking == null || now == null) {
            log.error("refundPayment[1]: booking or now is null");
            return Optional.empty();
        }
        if (booking.getStatus() != BookingStatus.CANCELLED) {
            log.warn("refundPayment[2]: refund is possible only for CANCELLED booking, current status = " + booking.getStatus());
            return Optional.empty();
        }
        Payment payment = booking.getPayment();
        if (payment == null) {
            log.warn("refundPayment[3]: booking " + booking.getId() + " has no payment");
            return Optional.empty();
        }
        if (payment.getStatus() != PaymentStatus.PAID) {
            log.warn("refundPayment[4]: payment " + payment.getId() + " has status " + payment.getStatus() + ", refund is impossible");
            return Optional.empty();
        }
        if (payment.getRefund() != null) {
            log.warn("refundPayment[5]: payment " + payment.getId() + " already has refund");
            return Optional.empty();
        }
        BigDecimal amount = MoneyUtils.round(payment.getAmount());
        if (amount.signum() <= 0) {
            log.warn("refundPayment[7]: payment " + payment.getId() + " has zero amount, there is nothing to refund");
            return Optional.empty();
        }
        Refund refund = new Refund();
        refund.setId(payment.getId());
        refund.setAmount(amount);
        refund.setReason(reason);
        refund.setCreatedAt(now);
        refund.setPayment(payment);
        payment.setRefund(refund);
        payment.setStatus(PaymentStatus.REFUNDED);
        log.info("refundPayment[6]: refund created, paymentId = " + payment.getId() + ", amount = " + refund.getAmount());
        return Optional.of(refund);
    }

    private boolean isPromoCodeValid(PromoCode promoCode, LocalDate date) {
        log.debug("isPromoCodeValid[0]: code = " + promoCode.getCode() + ", active = " + promoCode.isActive()
                + ", validFrom = " + promoCode.getValidFrom() + ", validTo = " + promoCode.getValidTo()
                + ", discountPercent = " + promoCode.getDiscountPercent() + ", date = " + date);
        if (!promoCode.isActive()) {
            log.warn("isPromoCodeValid[1]: promo code is not active");
            return false;
        }
        if (promoCode.getValidFrom() == null || promoCode.getValidTo() == null) {
            log.warn("isPromoCodeValid[2]: promo code has no validity period");
            return false;
        }
        if (date.isBefore(promoCode.getValidFrom()) || date.isAfter(promoCode.getValidTo())) {
            log.warn("isPromoCodeValid[3]: date " + date + " is outside of validity period");
            return false;
        }
        if (!EntityRules.isValidPercent(promoCode.getDiscountPercent())) {
            log.warn("isPromoCodeValid[4]: discountPercent is out of range 1..100");
            return false;
        }
        log.debug("isPromoCodeValid[5]: promo code is valid");
        return true;
    }
}