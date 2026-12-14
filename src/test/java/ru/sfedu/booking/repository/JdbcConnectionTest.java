package ru.sfedu.booking.repository;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.TestConfig;
import ru.sfedu.booking.exception.DataSourceException;

public class JdbcConnectionTest {

    private static final String HSQL_URL = StorageType.HSQL.key(Constants.JDBC_URL);

    @Test
    public void testConnect() {
        try (JdbcConnection connection = new JdbcConnection(new TestConfig(), StorageType.HSQL)) {
            Assert.assertTrue(connection.isAvailable());
            Assert.assertNotNull(connection.getConnection());
        }
    }

    @Test
    public void testTablesAreCreatedOnce() {
        try (JdbcConnection first = TestJdbc.connectOrSkip(StorageType.HSQL)) {
            DataStorage storage = DataStorage.jdbc(first);
            storage.history().create(TestHistory.newContent("addRoom"));
            try (JdbcConnection second = new JdbcConnection(new TestConfig(), StorageType.HSQL)) {
                Assert.assertEquals(1, DataStorage.jdbc(second).history().count());
            }
        }
    }

    @Test
    public void testIsNotAvailableAfterClose() {
        JdbcConnection connection = new JdbcConnection(new TestConfig(), StorageType.HSQL);
        connection.close();
        connection.close();
        Assert.assertFalse(connection.isAvailable());
    }

    @Test(expected = DataSourceException.class)
    public void testUnknownDriver() {
        new JdbcConnection(new TestConfig().with(HSQL_URL, "jdbc:nosuchdatabase:test"), StorageType.HSQL);
    }

    @Test(expected = DataSourceException.class)
    public void testMissingUrl() {
        new JdbcConnection(new TestConfig().with(HSQL_URL, null), StorageType.HSQL);
    }

    @Test(expected = DataSourceException.class)
    public void testWrongPassword() {
        try (JdbcConnection owner = new JdbcConnection(new TestConfig(), StorageType.HSQL)) {
            Assert.assertTrue(owner.isAvailable());
            new JdbcConnection(new TestConfig().with(StorageType.HSQL.key(Constants.JDBC_PASSWORD), "wrong"),
                    StorageType.HSQL);
        }
    }
}