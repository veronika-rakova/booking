package ru.sfedu.booking;

import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import ru.sfedu.booking.repository.DataStorage;
import ru.sfedu.booking.repository.MongoConnection;
import ru.sfedu.booking.repository.TestMongo;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

/**
 * Запускает каждый тест дважды: на хранилище в памяти и на тестовой базе MongoDB.
 * Если MongoDB не запущена, вторая половина пропускается.
 */
@RunWith(Parameterized.class)
public abstract class StorageTestBase {

    private static final String MEMORY = "memory";
    private static final String MONGO = "mongo";

    @Parameterized.Parameter
    public String mode;

    protected BookingClient api;
    protected TestEntities entities;

    @Parameterized.Parameters(name = "{0}")
    public static List<String> modes() {
        return Arrays.asList(MEMORY, MONGO);
    }

    @Before
    public void setUpStorage() {
        if (MONGO.equals(mode)) {
            MongoConnection connection = TestMongo.connectOrSkip();
            connection.getDatabase().drop();
            TestMongo.close(connection);
            api = newMongoClient();
        } else {
            api = new BookingClient(DataStorage.inMemory());
        }
        entities = new TestEntities(api);
    }

    @After
    public void tearDownStorage() {
        if (api != null) {
            api.close();
        }
    }

    public static BookingClient newMongoClient() {
        return new BookingClient(new PropertiesConfigurationUtil(), Constants.MONGO_TEST_DATABASE,
                Constants.MONGO_TEST_COLLECTION);
    }
}