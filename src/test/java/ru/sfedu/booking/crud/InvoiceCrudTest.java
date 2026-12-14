package ru.sfedu.booking.crud;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class InvoiceCrudTest extends CrudTestBase<Invoice, Long> {

    @Override
    protected CrudService<Invoice, Long> crud() {
        return api.invoices();
    }

    @Override
    protected EntitySettings<Invoice, Long> settings() {
        return EntityCatalog.INVOICE;
    }

    @Override
    protected Invoice newEntity() {
        return entities.newInvoice(entities.savedPayment());
    }

    @Override
    protected void change(Invoice entity) {
        entity.setPaid(false);
    }

    @Override
    protected void spoil(Invoice entity) {
        entity.setNumber(" ");
    }

    @Test
    public void testCreateDuplicateNumber() {
        Invoice first = saved();
        Invoice second = newEntity();
        second.setNumber(first.getNumber());
        Assert.assertFalse(crud().create(second).isPresent());
    }
}