package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PaymentStatus;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;

public class PaymentOperationsTest extends ClientFixture {

    private Booking newPendingBooking() {
        return api.createBooking(bookings, alice, greenRoom,
                LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 12, 0), 2, now).get();
    }

    @Test
    public void testChoosePaymentMethodRequestedAndPreferred() {
        Optional<PaymentMethod> requested = api.choosePaymentMethod(alice, PaymentMethod.SBP);
        Optional<PaymentMethod> preferred = api.choosePaymentMethod(alice, null);
        System.out.println("Requested: " + requested.orElse(null) + ", preferred: " + preferred.orElse(null));
        Assert.assertEquals(PaymentMethod.SBP, requested.get());
        Assert.assertEquals(PaymentMethod.CARD, preferred.get());
    }

    @Test
    public void testChoosePaymentMethodNoneAvailable() {
        Optional<PaymentMethod> result = api.choosePaymentMethod(bob, null);
        System.out.println("Method for Bob without preference: " + result.orElse(null));
        Assert.assertFalse(result.isPresent());
    }

    @Test
    public void testApplyPromoCodeValid() {
        Optional<BigDecimal> result = api.applyPromoCode(new BigDecimal("999.99"), sale10, LocalDate.of(2026, 12, 1));
        System.out.println("999.99 with SALE10: " + result.orElse(null));
        Assert.assertEquals(new BigDecimal("899.99"), result.get());
    }

    @Test
    public void testApplyPromoCodeExpiredInactiveOrNotStarted() {
        PromoCode future = new PromoCode();
        future.setCode("FUTURE5");
        future.setDiscountPercent(5);
        future.setValidFrom(LocalDate.of(2027, 1, 1));
        future.setValidTo(LocalDate.of(2027, 12, 31));
        future.setActive(true);
        LocalDate today = LocalDate.of(2026, 12, 1);
        Optional<BigDecimal> expired = api.applyPromoCode(new BigDecimal("1000"), expired20, today);
        Optional<BigDecimal> inactive = api.applyPromoCode(new BigDecimal("1000"), inactive15, today);
        Optional<BigDecimal> notStarted = api.applyPromoCode(new BigDecimal("1000"), future, today);
        System.out.println("expired = " + expired.isPresent() + ", inactive = " + inactive.isPresent()
                + ", notStarted = " + notStarted.isPresent());
        Assert.assertFalse(expired.isPresent());
        Assert.assertFalse(inactive.isPresent());
        Assert.assertFalse(notStarted.isPresent());
    }

    @Test
    public void testApplyPromoCodeInvalidAmountOrNull() {
        LocalDate today = LocalDate.of(2026, 12, 1);
        Optional<BigDecimal> zero = api.applyPromoCode(BigDecimal.ZERO, sale10, today);
        Optional<BigDecimal> nullCode = api.applyPromoCode(new BigDecimal("100"), null, today);
        System.out.println("zero amount = " + zero.isPresent() + ", null code = " + nullCode.isPresent());
        Assert.assertFalse(zero.isPresent());
        Assert.assertFalse(nullCode.isPresent());
    }

    @Test
    public void testPayBookingWithoutPromoCode() {
        Booking booking = newPendingBooking();
        Optional<Payment> result = api.payBooking(payments, booking, PaymentMethod.CASH, null, now);
        System.out.println("Payment: amount = " + result.map(Payment::getAmount).orElse(null)
                + ", invoice = " + result.map(p -> p.getInvoice().getNumber()).orElse(null)
                + ", booking status = " + booking.getStatus());
        Assert.assertTrue(result.isPresent());
        Payment payment = result.get();
        Assert.assertEquals(new BigDecimal("1000.00"), payment.getAmount());
        Assert.assertEquals(PaymentStatus.PAID, payment.getStatus());
        Assert.assertEquals("INV-3", payment.getInvoice().getNumber());
        Assert.assertTrue(payment.getInvoice().isPaid());
        Assert.assertNotNull(payment.getTransactionId());
        Assert.assertSame(payment, booking.getPayment());
        Assert.assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        Assert.assertEquals(3, payments.size());
    }

    @Test
    public void testPayBookingWithPromoCode() {
        Booking booking = newPendingBooking();
        Optional<Payment> result = api.payBooking(payments, booking, PaymentMethod.CARD, sale10, now);
        System.out.println("Payment with SALE10: " + result.map(Payment::getAmount).orElse(null));
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(new BigDecimal("900.00"), result.get().getAmount());
        Assert.assertSame(sale10, result.get().getPromoCode());
    }

    @Test
    public void testPayBookingWithExpiredPromoCode() {
        Booking booking = newPendingBooking();
        Optional<Payment> result = api.payBooking(payments, booking, PaymentMethod.CARD, expired20, now);
        System.out.println("Payment with expired code made: " + result.isPresent() + ", status = " + booking.getStatus());
        Assert.assertFalse(result.isPresent());
        Assert.assertEquals(BookingStatus.PENDING, booking.getStatus());
        Assert.assertNull(booking.getPayment());
    }

    @Test
    public void testPayBookingAlreadyPaidOrNullMethod() {
        Booking booking = newPendingBooking();
        Optional<Payment> nullMethod = api.payBooking(payments, booking, null, null, now);
        Optional<Payment> alreadyPaid = api.payBooking(payments, confirmedBooking, PaymentMethod.CARD, null, now);
        System.out.println("Null method: " + nullMethod.isPresent() + ", already paid: " + alreadyPaid.isPresent());
        Assert.assertFalse(nullMethod.isPresent());
        Assert.assertFalse(alreadyPaid.isPresent());
        Assert.assertEquals(2, payments.size());
    }

    @Test
    public void testRefundPaymentSuccess() {
        api.cancelBooking(confirmedBooking, "Client request", now);
        Optional<Refund> result = api.refundPayment(confirmedBooking, "Cancelled by client", now);
        System.out.println("Refund amount: " + result.map(Refund::getAmount).orElse(null)
                + ", payment status: " + bobPayment.getStatus());
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(new BigDecimal("1000.00"), result.get().getAmount());
        Assert.assertEquals(PaymentStatus.REFUNDED, bobPayment.getStatus());
        Assert.assertSame(result.get(), bobPayment.getRefund());
    }

    @Test
    public void testRefundPaymentTwice() {
        api.cancelBooking(confirmedBooking, "Client request", now);
        Optional<Refund> first = api.refundPayment(confirmedBooking, "First", now);
        Optional<Refund> second = api.refundPayment(confirmedBooking, "Second", now);
        System.out.println("First refund: " + first.isPresent() + ", second refund: " + second.isPresent());
        Assert.assertTrue(first.isPresent());
        Assert.assertFalse(second.isPresent());
    }

    @Test
    public void testRefundPaymentUnpaidOrNotCancelled() {
        Optional<Refund> unpaid = api.refundPayment(cancelledBooking, "No payment", now);
        Optional<Refund> notCancelled = api.refundPayment(confirmedBooking, "Still active", now);
        System.out.println("Refund unpaid: " + unpaid.isPresent() + ", refund not cancelled: " + notCancelled.isPresent());
        Assert.assertFalse(unpaid.isPresent());
        Assert.assertFalse(notCancelled.isPresent());
        Assert.assertEquals(PaymentStatus.PAID, bobPayment.getStatus());
    }

    @Test
    public void testCreatePromoCodeSuccess() {
        Optional<PromoCode> result = api.createPromoCode(promoCodes, " newyear25 ", 25,
                LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 10));
        System.out.println("Created promo code: " + result.map(PromoCode::getCode).orElse(null));
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals("NEWYEAR25", result.get().getCode());
        Assert.assertEquals(Long.valueOf(4L), result.get().getId());
        Assert.assertTrue(result.get().isActive());
        Assert.assertEquals(4, promoCodes.size());
    }

    @Test
    public void testCreatePromoCodeDuplicateOrInvalid() {
        Optional<PromoCode> duplicate = api.createPromoCode(promoCodes, "sale10", 5,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        Optional<PromoCode> badPercent = api.createPromoCode(promoCodes, "BIG", 150,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        Optional<PromoCode> badDates = api.createPromoCode(promoCodes, "BACK", 5,
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1));
        System.out.println("duplicate = " + duplicate.isPresent() + ", badPercent = " + badPercent.isPresent()
                + ", badDates = " + badDates.isPresent());
        Assert.assertFalse(duplicate.isPresent());
        Assert.assertFalse(badPercent.isPresent());
        Assert.assertFalse(badDates.isPresent());
        Assert.assertEquals(3, promoCodes.size());
    }

    @Test
    public void testDeactivatePromoCodeSuccess() {
        Optional<PromoCode> result = api.deactivatePromoCode(promoCodes, "sale10");
        System.out.println("SALE10 active after deactivation: " + sale10.isActive());
        Assert.assertTrue(result.isPresent());
        Assert.assertFalse(sale10.isActive());
    }

    @Test
    public void testDeactivatePromoCodeNotFoundOrAlreadyInactive() {
        Optional<PromoCode> notFound = api.deactivatePromoCode(promoCodes, "NOPE");
        Optional<PromoCode> alreadyInactive = api.deactivatePromoCode(promoCodes, "OFF15");
        System.out.println("Not found: " + notFound.isPresent() + ", already inactive returned: " + alreadyInactive.isPresent());
        Assert.assertFalse(notFound.isPresent());
        Assert.assertTrue(alreadyInactive.isPresent());
        Assert.assertFalse(alreadyInactive.get().isActive());
    }
}