package ru.sfedu.booking.repository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.utils.ConfigurationUtil;

public class JdbcConnection implements AutoCloseable {

    private static final Logger log = Logger.getLogger(JdbcConnection.class);

    private final Connection connection;

    public JdbcConnection(ConfigurationUtil config, StorageType type) {
        log.debug("JdbcConnection[0]: start, type = " + type + ", config = " + config.getConfigPath());
        String urlKey = type.key(Constants.JDBC_URL);
        Optional<String> url = config.getString(urlKey);
        if (url.isEmpty() || url.get().isBlank()) {
            String message = String.format(Constants.ERROR_JDBC_CONFIG, config.getConfigPath(), urlKey);
            log.error("JdbcConnection[1]: " + message);
            throw new DataSourceException(message);
        }
        String user = config.getString(type.key(Constants.JDBC_USER)).orElse("");
        String password = config.getString(type.key(Constants.JDBC_PASSWORD)).orElse("");
        try {
            this.connection = DriverManager.getConnection(url.get(), user, password);
        } catch (SQLException e) {
            String message = String.format(Constants.ERROR_STORAGE_UNAVAILABLE, type);
            log.error("JdbcConnection[2]: " + message + ": " + e.getMessage());
            throw new DataSourceException(message, e);
        }
        createTables();
        log.info("JdbcConnection[3]: connected to " + type);
    }

    private void createTables() {
        try (Statement statement = connection.createStatement()) {
            for (String sql : readSchema().split(Constants.SQL_SEPARATOR)) {
                if (!sql.isBlank()) {
                    statement.execute(sql.trim());
                }
            }
            log.debug("createTables[0]: tables are ready");
        } catch (SQLException | IOException e) {
            String message = String.format(Constants.ERROR_JDBC_SCHEMA, Constants.JDBC_SCHEMA_FILE);
            log.error("createTables[1]: " + message + ": " + e.getMessage());
            close();
            throw new DataSourceException(message, e);
        }
    }

    private String readSchema() throws IOException {
        try (InputStream stream = JdbcConnection.class.getClassLoader().getResourceAsStream(Constants.JDBC_SCHEMA_FILE)) {
            if (stream == null) {
                throw new IOException(Constants.JDBC_SCHEMA_FILE);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public boolean isAvailable() {
        try {
            boolean valid = connection.isValid(Constants.JDBC_CHECK_TIMEOUT_SECONDS);
            log.debug("isAvailable[0]: valid = " + valid);
            return valid;
        } catch (SQLException e) {
            log.error("isAvailable[1]: " + e.getMessage());
            return false;
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
            log.info("close[0]: database connection closed");
        } catch (SQLException e) {
            log.error("close[1]: " + e.getMessage());
        }
    }
}