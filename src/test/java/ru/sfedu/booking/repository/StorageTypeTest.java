package ru.sfedu.booking.repository;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.TestConfig;

public class StorageTypeTest {

    private StorageType read(String value) {
        return StorageType.fromConfig(new TestConfig().with(Constants.STORAGE_TYPE, value));
    }

    @Test
    public void testFromConfig() {
        for (StorageType type : StorageType.values()) {
            Assert.assertEquals(type, read(type.name()));
        }
        Assert.assertEquals(StorageType.HSQL, read(" hsql "));
    }

    @Test
    public void testFromConfigWrongValue() {
        Assert.assertEquals(StorageType.MONGO, read("oracle"));
        Assert.assertEquals(StorageType.MONGO, read(" "));
        Assert.assertEquals(StorageType.MONGO, read(null));
    }

    @Test
    public void testKey() {
        Assert.assertEquals("jdbc.mysql.url", StorageType.MYSQL.key(Constants.JDBC_URL));
        Assert.assertNotEquals(StorageType.HSQL.key(Constants.JDBC_USER), StorageType.MYSQL.key(Constants.JDBC_USER));
    }
}