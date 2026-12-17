package ru.sfedu.booking.repository;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.utils.ConfigurationUtil;

public class StorageSession implements AutoCloseable {

    private static final Logger log = Logger.getLogger(StorageSession.class);

    private final MongoConnection mongo;
    private JdbcConnection jdbc;
    private StorageType type;
    private DataStorage storage;

    public StorageSession(DataStorage storage) {
        this.mongo = null;
        this.type = StorageType.MEMORY;
        this.storage = storage;
    }

    public StorageSession(ConfigurationUtil config, StorageType type, String databaseKey, String historyCollectionKey) {
        this.mongo = connectMongo(config, databaseKey).orElse(null);
        this.type = type;
        String historyCollection = config.getString(historyCollectionKey).orElse(Constants.COLLECTION_HISTORY);
        try {
            this.storage = open(config, historyCollection);
        } catch (DataSourceException e) {
            log.error("StorageSession[0]: " + e.getMessage() + ", data is kept in memory until the program stops");
            this.type = StorageType.MEMORY;
            this.storage = DataStorage.inMemory();
        }
        if (mongo != null) {
            storage.keepHistoryIn(new MongoHistoryRepository(mongo.getDatabase(), historyCollection,
                    storage.journal()));
        }
        log.info("StorageSession[1]: entities are stored in " + this.type + ", history is stored in "
                + (mongo != null ? StorageType.MONGO : this.type));
    }

    private static Optional<MongoConnection> connectMongo(ConfigurationUtil config, String databaseKey) {
        try {
            MongoConnection connection = new MongoConnection(config, databaseKey);
            if (connection.isAvailable()) {
                return Optional.of(connection);
            }
            connection.close();
        } catch (DataSourceException e) {
            log.error("connectMongo[0]: " + e.getMessage());
        }
        return Optional.empty();
    }

    private DataStorage open(ConfigurationUtil config, String historyCollection) {
        return switch (type) {
            case MONGO -> openMongo(historyCollection);
            case HSQL, MYSQL -> openJdbc(config);
            case CSV -> DataStorage.csv(directory(config));
            case XML -> DataStorage.xml(directory(config));
            case MEMORY -> DataStorage.inMemory();
        };
    }

    private DataStorage openMongo(String historyCollection) {
        if (mongo == null) {
            throw new DataSourceException(String.format(Constants.ERROR_STORAGE_UNAVAILABLE, type));
        }
        return DataStorage.mongo(mongo.getDatabase(), historyCollection);
    }

    private DataStorage openJdbc(ConfigurationUtil config) {
        jdbc = new JdbcConnection(config, type);
        return DataStorage.jdbc(jdbc);
    }

    private static Path directory(ConfigurationUtil config) {
        Optional<String> path = config.getString(Constants.STORAGE_FILES_PATH);
        if (path.isEmpty() || path.get().isBlank()) {
            throw new DataSourceException(String.format(Constants.ERROR_FILES_CONFIG, config.getConfigPath(),
                    Constants.STORAGE_FILES_PATH));
        }
        try {
            return Paths.get(path.get().trim());
        } catch (InvalidPathException e) {
            throw new DataSourceException(String.format(Constants.ERROR_WRONG_PATH, path.get()), e);
        }
    }

    public DataStorage getStorage() {
        return storage;
    }

    public StorageType getType() {
        return type;
    }

    public boolean isMongoAvailable() {
        return mongo != null && mongo.isAvailable();
    }

    @Override
    public void close() {
        if (jdbc != null) {
            jdbc.close();
        }
        if (mongo != null) {
            mongo.close();
        }
    }
}