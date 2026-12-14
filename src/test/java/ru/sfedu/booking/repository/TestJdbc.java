package ru.sfedu.booking.repository;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.junit.Assume;

import ru.sfedu.booking.TestConfig;
import ru.sfedu.booking.exception.DataSourceException;

public final class TestJdbc {

    private static final List<String> TABLES = List.of("history", "notifications", "reviews", "refunds", "invoices",
            "payments", "bookings", "promo_codes", "availability_slots", "rooms", "users");

    private static boolean mysqlIsMissing;

    private TestJdbc() {
    }

    public static JdbcConnection connectOrSkip(StorageType type) {
        Assume.assumeFalse("MySQL is not available, test is skipped", type == StorageType.MYSQL && mysqlIsMissing);
        try (JdbcConnection old = new JdbcConnection(new TestConfig(), type)) {
            dropTables(old);
        } catch (DataSourceException e) {
            if (type != StorageType.MYSQL) {
                throw e;
            }
            mysqlIsMissing = true;
            Assume.assumeNoException("MySQL is not available, test is skipped", e);
        }
        return new JdbcConnection(new TestConfig(), type);
    }

    private static void dropTables(JdbcConnection connection) {
        try (Statement statement = connection.getConnection().createStatement()) {
            for (String table : TABLES) {
                statement.execute("DROP TABLE IF EXISTS " + table);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}