package ru.sfedu.booking.crud;

import java.math.BigDecimal;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class RefundCrudTest extends CrudTestBase<Refund, Long> {

    @Override
    protected CrudService<Refund, Long> crud() {
        return api.refunds();
    }

    @Override
    protected EntitySettings<Refund, Long> settings() {
        return EntityCatalog.REFUND;
    }

    @Override
    protected Refund newEntity() {
        return entities.newRefund(entities.savedPayment());
    }

    @Override
    protected void change(Refund entity) {
        entity.setReason("Другая причина");
    }

    @Override
    protected void spoil(Refund entity) {
        entity.setAmount(new BigDecimal("2000.01"));
    }

    @Test
    public void testCreateForMissingPayment() {
        Refund refund = newEntity();
        refund.getPayment().setId(999L);
        Assert.assertFalse(crud().create(refund).isPresent());
    }
}