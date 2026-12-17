package ru.sfedu.booking.repository;

import java.nio.file.Path;

import ru.sfedu.booking.Constants;

public class TestStorage implements AutoCloseable {

    private final StorageType type;
    private DataStorage storage;
    private JdbcConnection jdbc;
    private MongoConnection mongo;

    public TestStorage(StorageType type, Path directory) {
        this.type = type;
        this.storage = open(directory);
    }

    private DataStorage open(Path directory) {
        return switch (type) {
            case MEMORY -> DataStorage.inMemory();
            case CSV -> DataStorage.csv(directory);
            case XML -> DataStorage.xml(directory);
            case HSQL, MYSQL -> {
                jdbc = TestJdbc.connectOrSkip(type);
                yield DataStorage.jdbc(jdbc);
            }
            case MONGO -> {
                mongo = TestMongo.connectOrSkip();
                mongo.getDatabase().drop();
                yield DataStorage.mongo(mongo.getDatabase(), Constants.COLLECTION_HISTORY);
            }
        };
    }

    public DataStorage get() {
        return storage;
    }

    public JdbcConnection jdbc() {
        return jdbc;
    }

    public BreakableHistory breakableHistory() {
        BreakableHistory history = new BreakableHistory(storage.history());
        storage.keepHistoryIn(history);
        return history;
    }

    @Override
    public void close() {
        if (jdbc != null) {
            jdbc.close();
        }
        if (mongo != null) {
            TestMongo.close(mongo);
        }
    }
}