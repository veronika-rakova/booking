package ru.sfedu.booking.crud;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.StorageTestBase;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

/**
 * Общие проверки CRUD. Наследник описывает одну сущность, а все тесты ниже выполняются для неё сами.
 */
public abstract class CrudTestBase<T, ID> extends StorageTestBase {

    protected abstract CrudService<T, ID> crud();

    protected abstract EntitySettings<T, ID> settings();

    /** Новый правильный объект, при каждом вызове другой. */
    protected abstract T newEntity();

    /** Меняет в объекте одно поле на другое правильное значение. */
    protected abstract void change(T entity);

    /** Делает объект неправильным. */
    protected abstract void spoil(T entity);

    protected ID idOf(T entity) {
        return settings().getId(entity);
    }

    protected T saved() {
        return crud().create(newEntity()).orElseThrow();
    }

    private void assertStored(T expected) {
        T found = crud().findById(idOf(expected)).orElseThrow();
        Assert.assertEquals(settings().toMap(expected), settings().toMap(found));
    }

    @Test
    public void testCreate() {
        T entity = newEntity();
        Assert.assertTrue(crud().create(entity).isPresent());
        Assert.assertNotNull(idOf(entity));
        assertStored(entity);
    }

    @Test
    public void testCreateNull() {
        Assert.assertFalse(crud().create(null).isPresent());
        Assert.assertTrue(crud().findAll().isEmpty());
    }

    @Test
    public void testCreateInvalid() {
        T entity = newEntity();
        spoil(entity);
        Assert.assertFalse(crud().create(entity).isPresent());
        Assert.assertTrue(crud().findAll().isEmpty());
    }

    @Test
    public void testCreateDuplicateId() {
        T first = saved();
        T second = newEntity();
        settings().setId(second, idOf(first));
        Assert.assertFalse(crud().create(second).isPresent());
        Assert.assertEquals(1, crud().findAll().size());
        assertStored(first);
    }

    @Test
    public void testReadById() {
        T first = saved();
        T second = saved();
        Assert.assertNotEquals(idOf(first), idOf(second));
        assertStored(first);
        assertStored(second);
    }

    @Test
    public void testReadMissingId() {
        saved();
        Assert.assertFalse(crud().findById(settings().newId(999)).isPresent());
        Assert.assertFalse(crud().findById(null).isPresent());
    }

    @Test
    public void testReadAll() {
        saved();
        saved();
        Assert.assertEquals(2, crud().findAll().size());
    }

    @Test
    public void testReadAllEmpty() {
        Assert.assertTrue(crud().findAll().isEmpty());
    }

    @Test
    public void testUpdate() {
        T entity = saved();
        Object before = settings().toMap(entity);
        change(entity);
        Assert.assertNotEquals(before, settings().toMap(entity));
        Assert.assertTrue(crud().update(entity).isPresent());
        assertStored(entity);
    }

    @Test
    public void testUpdateMissing() {
        T entity = newEntity();
        settings().setId(entity, settings().newId(999));
        Assert.assertFalse(crud().update(entity).isPresent());
        Assert.assertFalse(crud().update(null).isPresent());
        Assert.assertTrue(crud().findAll().isEmpty());
    }

    @Test
    public void testUpdateInvalid() {
        T entity = saved();
        Object before = settings().toMap(entity);
        spoil(entity);
        Assert.assertFalse(crud().update(entity).isPresent());
        Assert.assertEquals(before, settings().toMap(crud().findById(idOf(entity)).orElseThrow()));
    }

    @Test
    public void testDelete() {
        T first = saved();
        T second = saved();
        Assert.assertTrue(crud().delete(idOf(first)));
        Assert.assertFalse(crud().findById(idOf(first)).isPresent());
        assertStored(second);
    }

    @Test
    public void testDeleteMissing() {
        saved();
        Assert.assertFalse(crud().delete(settings().newId(999)));
        Assert.assertFalse(crud().delete(null));
        Assert.assertEquals(1, crud().findAll().size());
    }
}