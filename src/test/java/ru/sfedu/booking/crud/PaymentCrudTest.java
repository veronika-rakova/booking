package ru.sfedu.booking.crud;

import java.math.BigDecimal;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class PaymentCrudTest extends CrudTestBase<Payment, Long> {

    @Override
    protected CrudService<Payment, Long> crud() {
        return api.payments();
    }

    @Override
    protected EntitySettings<Payment, Long> settings() {
        return EntityCatalog.PAYMENT;
    }

    @Override
    protected Payment newEntity() {
        return entities.newPayment(entities.savedBooking());
    }

    @Override
    protected void change(Payment entity) {
        entity.setTransactionId("TX-2");
    }

    @Override
    protected void spoil(Payment entity) {
        entity.setAmount(new BigDecimal("-1.00"));
    }

    @Test
    public void testSecondPaymentOfBookingIsRefused() {
        Payment payment = saved();
        Assert.assertFalse(crud().create(entities.newPayment(payment.getBooking())).isPresent());
    }

    @Test
    public void testDeletePaymentWithInvoiceIsRefused() {
        Payment payment = saved();
        api.invoices().create(entities.newInvoice(payment));
        Assert.assertFalse(crud().delete(payment.getId()));
    }
}