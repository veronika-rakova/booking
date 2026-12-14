package ru.sfedu.booking.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;

public class JdbcEntityRepository<T, ID> implements EntityRepository<T, ID> {

    private static final Logger log = Logger.getLogger(JdbcEntityRepository.class);

    private interface SqlAction<R> {
        R run() throws SQLException;
    }

    private final Connection connection;
    private final EntitySettings<T, ID> settings;
    private final String table;
    private final Map<String, Integer> columns;

    public JdbcEntityRepository(JdbcConnection connection, EntitySettings<T, ID> settings) {
        this.connection = connection.getConnection();
        this.settings = settings;
        this.table = settings.getCollection();
        this.columns = execute("readColumns", this::readColumns);
    }

    private Map<String, Integer> readColumns() throws SQLException {
        Map<String, Integer> result = new LinkedHashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(String.format(Constants.SQL_EMPTY_SELECT, table))) {
            ResultSetMetaData metaData = rows.getMetaData();
            for (int i = 1; i <= metaData.getColumnCount(); i++) {
                result.put(toField(metaData.getColumnName(i)), metaData.getColumnType(i));
            }
        }
        log.debug("readColumns[0]: table = " + table + ", fields = " + result.keySet());
        return result;
    }

    static String toField(String column) {
        StringBuilder result = new StringBuilder();
        for (String word : column.toLowerCase(Locale.ROOT).split("_")) {
            if (result.length() == 0) {
                result.append(word);
            } else {
                result.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
            }
        }
        return result.toString();
    }

    static String toColumn(String field) {
        return field.replaceAll("([A-Z])", "_$1").toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean create(T entity) {
        if (entity == null) {
            log.error("create[0]: entity is null, table = " + table);
            return false;
        }
        return execute("create", () -> insert(entity));
    }

    private boolean insert(T entity) throws SQLException {
        if (settings.getId(entity) == null && columns.get(Constants.FIELD_ID) != Types.BIGINT) {
            settings.setId(entity, settings.newId(0));
        }
        ID id = settings.getId(entity);
        if (id != null && exists(id)) {
            log.warn("insert[0]: id " + id + " already exists in " + table);
            return false;
        }
        Map<String, Object> row = settings.toRow(entity);
        List<String> fields = new ArrayList<>(columns.keySet());
        fields.removeIf(field -> row.get(field) == null);
        String names = fields.stream().map(JdbcEntityRepository::toColumn).collect(Collectors.joining(", "));
        String marks = String.join(", ", Collections.nCopies(fields.size(), "?"));
        String sql = String.format(Constants.SQL_INSERT, table, names, marks);
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(statement, 1, fields, row);
            statement.executeUpdate();
            if (id == null) {
                readGeneratedId(statement, entity);
            }
        }
        log.info("insert[1]: created in " + table + ", id = " + settings.getId(entity));
        return true;
    }

    private void readGeneratedId(PreparedStatement statement, T entity) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("Generated id is not returned");
            }
            settings.setId(entity, settings.newId(keys.getLong(1)));
        }
    }

    private boolean exists(ID id) throws SQLException {
        Map<String, Object> conditions = new LinkedHashMap<>();
        conditions.put(Constants.FIELD_ID, id);
        return countRows(conditions) > 0;
    }

    @Override
    public Optional<T> findById(ID id) {
        List<T> found = findByField(Constants.FIELD_ID, id);
        if (found.isEmpty()) {
            log.warn("findById[0]: id " + id + " not found in " + table);
            return Optional.empty();
        }
        return Optional.of(found.get(0));
    }

    @Override
    public List<T> findAll() {
        return execute("findAll", () -> select(new LinkedHashMap<>()));
    }

    @Override
    public List<T> findByField(String field, Object value) {
        if (value == null || !columns.containsKey(field)) {
            log.error("findByField[0]: value is null or table " + table + " has no field " + field);
            return new ArrayList<>();
        }
        Map<String, Object> conditions = new LinkedHashMap<>();
        conditions.put(field, value);
        return execute("findByField", () -> select(conditions));
    }

    private List<T> select(Map<String, Object> conditions) throws SQLException {
        addOwnType(conditions);
        String order = columns.containsKey(Constants.HISTORY_FIELD_CREATED_DATE)
                ? Constants.HISTORY_FIELD_CREATED_DATE : Constants.FIELD_ID;
        String sql = String.format(Constants.SQL_SELECT, table, where(conditions), toColumn(order));
        List<T> result = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            fill(statement, 1, new ArrayList<>(conditions.keySet()), conditions);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(settings.fromRow(readRow(rows)));
                }
            }
        }
        log.debug("select[0]: table = " + table + ", found = " + result.size());
        return result;
    }

    @Override
    public boolean update(T entity) {
        if (entity == null || settings.getId(entity) == null) {
            log.error("update[0]: entity or its id is null, table = " + table);
            return false;
        }
        Map<String, Object> row = settings.toRow(entity);
        List<String> fields = new ArrayList<>(columns.keySet());
        fields.remove(Constants.FIELD_ID);
        String changes = fields.stream().map(field -> toColumn(field) + " = ?").collect(Collectors.joining(", "));
        Map<String, Object> conditions = byId(settings.getId(entity));
        String sql = String.format(Constants.SQL_UPDATE, table, changes, where(conditions));
        boolean updated = execute("update", () -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                fill(statement, 1, fields, row);
                fill(statement, fields.size() + 1, new ArrayList<>(conditions.keySet()), conditions);
                return statement.executeUpdate() > 0;
            }
        });
        log.info("update[1]: table = " + table + ", id = " + settings.getId(entity) + ", updated = " + updated);
        return updated;
    }

    @Override
    public boolean deleteById(ID id) {
        if (id == null) {
            log.error("deleteById[0]: id is null, table = " + table);
            return false;
        }
        Map<String, Object> conditions = byId(id);
        String sql = String.format(Constants.SQL_DELETE, table, where(conditions));
        boolean deleted = execute("deleteById", () -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                fill(statement, 1, new ArrayList<>(conditions.keySet()), conditions);
                return statement.executeUpdate() > 0;
            }
        });
        log.info("deleteById[1]: table = " + table + ", id = " + id + ", deleted = " + deleted);
        return deleted;
    }

    @Override
    public long count() {
        Map<String, Object> conditions = new LinkedHashMap<>();
        addOwnType(conditions);
        return execute("count", () -> countRows(conditions));
    }

    private long countRows(Map<String, Object> conditions) throws SQLException {
        String sql = String.format(Constants.SQL_COUNT, table, where(conditions));
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            fill(statement, 1, new ArrayList<>(conditions.keySet()), conditions);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getLong(1) : 0;
            }
        }
    }

    private Map<String, Object> byId(ID id) {
        Map<String, Object> conditions = new LinkedHashMap<>();
        conditions.put(Constants.FIELD_ID, id);
        addOwnType(conditions);
        return conditions;
    }

    private void addOwnType(Map<String, Object> conditions) {
        settings.getUserType().ifPresent(userType -> conditions.put(Constants.JSON_USER_TYPE_PROPERTY, userType));
    }

    private String where(Map<String, Object> conditions) {
        if (conditions.isEmpty()) {
            return "";
        }
        return conditions.keySet().stream()
                .map(field -> toColumn(field) + " = ?")
                .collect(Collectors.joining(" AND ", " WHERE ", ""));
    }

    private void fill(PreparedStatement statement, int firstIndex, List<String> fields, Map<String, Object> values)
            throws SQLException {
        for (int i = 0; i < fields.size(); i++) {
            String field = fields.get(i);
            statement.setObject(firstIndex + i, toSqlValue(columns.get(field), values.get(field)));
        }
    }

    private Object toSqlValue(int columnType, Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value);
        return switch (columnType) {
            case Types.TIMESTAMP -> LocalDateTime.parse(text);
            case Types.DATE -> LocalDate.parse(text);
            case Types.TIME -> LocalTime.parse(text);
            case Types.DECIMAL -> new BigDecimal(text);
            case Types.VARCHAR -> text;
            default -> value;
        };
    }

    private Map<String, Object> readRow(ResultSet rows) throws SQLException {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> column : columns.entrySet()) {
            String name = toColumn(column.getKey());
            Object value = switch (column.getValue()) {
                case Types.TIMESTAMP -> rows.getObject(name, LocalDateTime.class);
                case Types.DATE -> rows.getObject(name, LocalDate.class);
                case Types.TIME -> rows.getObject(name, LocalTime.class);
                default -> rows.getObject(name);
            };
            result.put(column.getKey(), value);
        }
        return result;
    }

    private <R> R execute(String operation, SqlAction<R> action) {
        try {
            return action.run();
        } catch (SQLException | ClassCastException | IllegalArgumentException | DateTimeException e) {
            String message = String.format(Constants.ERROR_STORAGE, operation, table);
            log.error("execute[0]: " + message + ": " + e.getMessage());
            throw new DataSourceException(message, e);
        }
    }
}