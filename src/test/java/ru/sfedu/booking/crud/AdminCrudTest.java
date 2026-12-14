package ru.sfedu.booking.crud;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class AdminCrudTest extends CrudTestBase<Admin, Long> {

    @Override
    protected CrudService<Admin, Long> crud() {
        return api.admins();
    }

    @Override
    protected EntitySettings<Admin, Long> settings() {
        return EntityCatalog.ADMIN;
    }

    @Override
    protected Admin newEntity() {
        return entities.newAdmin();
    }

    @Override
    protected void change(Admin entity) {
        entity.setDepartment("HR");
    }

    @Override
    protected void spoil(Admin entity) {
        entity.setAdminLevel(0);
    }

    @Test
    public void testAdminIsNotClient() {
        Admin admin = saved();
        Assert.assertTrue(api.clients().findAll().isEmpty());
        Assert.assertFalse(api.clients().findById(admin.getId()).isPresent());
        Assert.assertFalse(api.clients().delete(admin.getId()));
    }
}