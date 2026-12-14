package ru.sfedu.booking.repository;

import org.junit.Assume;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

/**
 * Подключение тестов к отдельной тестовой базе. Без запущенной MongoDB тесты пропускаются, а не падают.
 */
public final class TestMongo {

    private static Boolean available;

    private TestMongo() {
    }

    public static MongoConnection connectOrSkip() {
        MongoConnection connection = null;
        if (available == null || available) {
            connection = new MongoConnection(new PropertiesConfigurationUtil(), Constants.MONGO_TEST_DATABASE);
            available = connection.isAvailable();
        }
        if (!available) {
            close(connection);
        }
        Assume.assumeTrue("MongoDB is not available, test is skipped", available);
        return connection;
    }

    public static void close(MongoConnection connection) {
        if (connection != null) {
            connection.close();
        }
    }
}