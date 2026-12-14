package ru.sfedu.booking;

import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import ru.sfedu.booking.repository.DataStorage;
import ru.sfedu.booking.repository.JdbcConnection;
import ru.sfedu.booking.repository.MongoConnection;
import ru.sfedu.booking.repository.StorageType;
import ru.sfedu.booking.repository.TestJdbc;
import ru.sfedu.booking.repository.TestMongo;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

@RunWith(Parameterized.class)
public abstract class StorageTestBase {

    @Parameterized.Parameter
    public StorageType mode;

    @Rule
    public TemporaryFolder dataFolder = new TemporaryFolder();

    protected BookingClient api;
    protected TestEntities entities;
    private JdbcConnection connection;

    @Parameterized.Parameters(name = "{0}")
    public static List<StorageType> modes() {
        return Arrays.asList(StorageType.values());
    }

    @Before
    public void setUpStorage() {
        api = switch (mode) {
            case MEMORY -> new BookingClient(DataStorage.inMemory());
            case MONGO -> newCleanMongoClient();
            case HSQL, MYSQL -> newCleanJdbcClient();
            case CSV -> new BookingClient(DataStorage.csv(dataFolder.getRoot().toPath()));
            case XML -> new BookingClient(DataStorage.xml(dataFolder.getRoot().toPath()));
        };
        entities = new TestEntities(api);
    }

    @After
    public void tearDownStorage() {
        if (api != null) {
            api.close();
        }
        if (connection != null) {
            connection.close();
        }
    }

    private BookingClient newCleanJdbcClient() {
        connection = TestJdbc.connectOrSkip(mode);
        return new BookingClient(DataStorage.jdbc(connection));
    }

    private static BookingClient newCleanMongoClient() {
        MongoConnection connection = TestMongo.connectOrSkip();
        connection.getDatabase().drop();
        TestMongo.close(connection);
        return newMongoClient();
    }

    public static BookingClient newMongoClient() {
        return new BookingClient(new PropertiesConfigurationUtil(), Constants.MONGO_TEST_DATABASE,
                Constants.MONGO_TEST_COLLECTION);
    }
}