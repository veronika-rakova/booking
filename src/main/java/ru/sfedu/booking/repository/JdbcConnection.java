package ru.sfedu.booking.repository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.function.Supplier;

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
            this.connection.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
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

    public <R> R inTransaction(Supplier<R> action) {
        if (isInTransaction()) {
            return action.get();
        }
        setAutoCommit(false);
        try {
            R result = action.get();
            connection.commit();
            log.debug("inTransaction[0]: committed");
            return result;
        } catch (SQLException e) {
            rollback();
            throw transactionFailure(e);
        } catch (RuntimeException e) {
            rollback();
            throw e;
        } finally {
            restoreAutoCommit();
        }
    }

    private boolean isInTransaction() {
        try {
            if (connection.isClosed()) {
                throw new SQLException("connection is closed");
            }
            return !connection.getAutoCommit();
        } catch (SQLException e) {
            throw transactionFailure(e);
        }
    }

    private void setAutoCommit(boolean value) {
        try {
            connection.setAutoCommit(value);
        } catch (SQLException e) {
            throw transactionFailure(e);
        }
    }

    private void restoreAutoCommit() {
        try {
            if (!connection.isClosed()) {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            log.error("restoreAutoCommit[0]: " + e.getMessage());
        }
    }

    private void rollback() {
        try {
            connection.rollback();
            log.warn("rollback[0]: changes are undone");
        } catch (SQLException e) {
            log.error("rollback[1]: connection is lost, the database undoes the changes itself: " + e.getMessage());
        }
    }

    private static DataSourceException transactionFailure(SQLException cause) {
        log.error("transactionFailure[0]: " + cause.getMessage());
        return new DataSourceException(Constants.ERROR_TRANSACTION, cause);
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