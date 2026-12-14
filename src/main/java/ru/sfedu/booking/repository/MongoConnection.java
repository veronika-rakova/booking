package ru.sfedu.booking.repository;

import java.util.Optional;

import org.apache.log4j.Logger;
import org.bson.Document;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.utils.ConfigurationUtil;

/**
 * Подключение к MongoDB. Адрес, порт, время ожидания и имя базы берутся из файла конфигурации.
 */
public class MongoConnection implements AutoCloseable {

    private static final Logger log = Logger.getLogger(MongoConnection.class);

    private final MongoClient client;
    private final MongoDatabase database;

    /**
     * Создаёт подключение по параметрам из конфигурации.
     *
     * @param config      источник настроек (properties, yml или xml)
     * @param databaseKey ключ, под которым в конфигурации лежит имя базы
     */
    public MongoConnection(ConfigurationUtil config, String databaseKey) {
        log.debug("MongoConnection[0]: start, config = " + config.getConfigPath() + ", databaseKey = " + databaseKey);
        Optional<String> host = config.getString(Constants.MONGO_HOST);
        Optional<Integer> port = config.getInt(Constants.MONGO_PORT);
        Optional<Integer> timeout = config.getInt(Constants.MONGO_TIMEOUT_MS);
        Optional<String> databaseName = config.getString(databaseKey);
        if (host.isEmpty() || port.isEmpty() || timeout.isEmpty() || databaseName.isEmpty()) {
            throw wrongConfig(config, null);
        }
        try {
            this.client = MongoClients.create(
                    String.format(Constants.MONGO_URI_TEMPLATE, host.get(), port.get(), timeout.get()));
            this.database = client.getDatabase(databaseName.get());
        } catch (MongoException | IllegalArgumentException e) {
            throw wrongConfig(config, e);
        }
        log.info("MongoConnection[1]: client created for " + host.get() + ":" + port.get() + "/" + databaseName.get());
    }

    private static DataSourceException wrongConfig(ConfigurationUtil config, Exception cause) {
        String message = String.format(Constants.ERROR_MONGO_CONFIG, config.getConfigPath());
        log.error("wrongConfig[0]: " + message);
        return new DataSourceException(message, cause);
    }

    /**
     * Проверяет соединение командой ping.
     *
     * @return true, если сервер ответил
     */
    public boolean isAvailable() {
        try {
            database.runCommand(new Document(Constants.MONGO_PING_COMMAND, 1));
            log.info("isAvailable[0]: MongoDB is available, database = " + database.getName());
            return true;
        } catch (MongoException | IllegalStateException e) {
            log.error("isAvailable[1]: MongoDB is not available: " + e.getMessage());
            return false;
        }
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    @Override
    public void close() {
        client.close();
        log.info("close[0]: MongoDB connection closed");
    }
}