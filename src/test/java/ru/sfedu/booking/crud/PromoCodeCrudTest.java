package ru.sfedu.booking.crud;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class PromoCodeCrudTest extends CrudTestBase<PromoCode, Long> {

    @Override
    protected CrudService<PromoCode, Long> crud() {
        return api.promoCodes();
    }

    @Override
    protected EntitySettings<PromoCode, Long> settings() {
        return EntityCatalog.PROMO_CODE;
    }

    @Override
    protected PromoCode newEntity() {
        return entities.newPromoCode();
    }

    @Override
    protected void change(PromoCode entity) {
        entity.setActive(false);
    }

    @Override
    protected void spoil(PromoCode entity) {
        entity.setDiscountPercent(101);
    }

    @Test
    public void testCreateDuplicateCode() {
        PromoCode first = saved();
        PromoCode second = newEntity();
        second.setCode(first.getCode());
        Assert.assertFalse(crud().create(second).isPresent());
    }

    @Test
    public void testDeleteUsedPromoCodeIsRefused() {
        PromoCode promoCode = saved();
        Payment payment = entities.newPayment(entities.savedBooking());
        payment.setPromoCode(promoCode);
        Assert.assertTrue(api.payments().create(payment).isPresent());
        Assert.assertFalse(crud().delete(promoCode.getId()));
    }
}