package ru.sfedu.booking.dataprovider;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

public abstract class AbstractFileDataProvider implements IDataProvider {

    private static final Logger log = Logger.getLogger(AbstractFileDataProvider.class);

    private final Path filePath;

    protected AbstractFileDataProvider(Path filePath) {
        this.filePath = filePath;
        log.debug("AbstractFileDataProvider[0]: file = " + filePath.toAbsolutePath());
    }

    protected static Path pathFromConfig(String key) {
        log.debug("pathFromConfig[0]: key = " + key);
        Optional<String> value = new PropertiesConfigurationUtil().getString(key);
        if (value.isEmpty() || value.get().isBlank()) {
            String message = String.format(Constants.ERROR_CONFIG_PATH, key);
            log.error("pathFromConfig[1]: " + message);
            throw new DataSourceException(message);
        }
        log.debug("pathFromConfig[2]: path = " + value.get());
        return toPath(value.get());
    }

    protected static Path toPath(String path) {
        if (path == null) {
            String message = String.format(Constants.ERROR_NULL_ARGUMENT, Constants.ARGUMENT_PATH);
            log.error("toPath[0]: " + message);
            throw new DataSourceException(message);
        }
        try {
            return Paths.get(path);
        } catch (InvalidPathException e) {
            String message = String.format(Constants.ERROR_WRONG_PATH, path);
            log.error("toPath[1]: " + message);
            throw new DataSourceException(message, e);
        }
    }

    protected abstract List<Room> readRecords(Path file) throws IOException;

    protected abstract void writeRecords(Path file, List<Room> rooms) throws IOException;

    protected void checkNotNull(Object value, String name) {
        if (value == null) {
            String message = String.format(Constants.ERROR_NULL_ARGUMENT, name);
            log.error("checkNotNull[0]: " + message);
            throw new DataSourceException(message);
        }
    }

    protected List<Room> readAll() {
        log.debug("readAll[0]: start, file = " + filePath);
        try {
            List<Room> rooms = readRecords(filePath);
            log.debug("readAll[1]: records read = " + rooms.size());
            return rooms;
        } catch (IOException e) {
            String message = String.format(Constants.ERROR_IO, filePath);
            log.error("readAll[2]: " + message + ": " + e.getMessage());
            throw new DataSourceException(message, e);
        }
    }

    protected void writeAll(List<Room> rooms) {
        log.debug("writeAll[0]: start, file = " + filePath + ", records = " + rooms.size());
        try {
            writeRecords(filePath, rooms);
            log.debug("writeAll[1]: file written");
        } catch (IOException e) {
            String message = String.format(Constants.ERROR_IO, filePath);
            log.error("writeAll[2]: " + message + ": " + e.getMessage());
            throw new DataSourceException(message, e);
        }
    }

    @Override
    public String getFilePath() {
        return filePath.toString();
    }

    @Override
    public void initDataSource() {
        log.debug("initDataSource[0]: start, file = " + filePath.toAbsolutePath());
        try {
            Path parent = filePath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
                log.debug("initDataSource[1]: directory ready: " + parent);
            }
            if (Files.exists(filePath) && Files.size(filePath) > 0) {
                log.info("initDataSource[2]: file already exists, data is kept: " + filePath);
                return;
            }
        } catch (IOException e) {
            String message = String.format(Constants.ERROR_IO, filePath);
            log.error("initDataSource[3]: " + message + ": " + e.getMessage());
            throw new DataSourceException(message, e);
        }
        writeAll(new ArrayList<>());
        log.info("initDataSource[4]: empty data file created: " + filePath);
    }

    @Override
    public Room saveRecord(Room room) {
        log.debug("saveRecord[0]: start, id = " + (room == null ? null : room.getId()));
        checkNotNull(room, Constants.ARGUMENT_ROOM);
        List<Room> rooms = readAll();
        if (room.getId() == null) {
            long nextId = rooms.stream()
                    .map(Room::getId)
                    .filter(Objects::nonNull)
                    .mapToLong(Long::longValue)
                    .max()
                    .orElse(0L) + 1;
            room.setId(nextId);
            log.debug("saveRecord[1]: new id assigned = " + nextId);
        }
        int index = -1;
        for (int i = 0; i < rooms.size(); i++) {
            if (room.getId().equals(rooms.get(i).getId())) {
                index = i;
                break;
            }
        }
        if (index >= 0) {
            rooms.set(index, room);
            log.info("saveRecord[2]: record updated, id = " + room.getId());
        } else {
            rooms.add(room);
            log.info("saveRecord[3]: record created, id = " + room.getId());
        }
        writeAll(rooms);
        return room;
    }

    @Override
    public boolean deleteRecord(Room room) {
        log.debug("deleteRecord[0]: start, id = " + (room == null ? null : room.getId()));
        checkNotNull(room, Constants.ARGUMENT_ROOM);
        if (room.getId() == null) {
            log.warn("deleteRecord[1]: room has no id, nothing to delete");
            return false;
        }
        List<Room> rooms = readAll();
        boolean removed = rooms.removeIf(item -> room.getId().equals(item.getId()));
        if (!removed) {
            log.warn("deleteRecord[2]: record not found, id = " + room.getId());
            return false;
        }
        writeAll(rooms);
        log.info("deleteRecord[3]: record deleted, id = " + room.getId());
        return true;
    }

    @Override
    public Optional<Room> getRecordById(long id) {
        log.debug("getRecordById[0]: start, id = " + id);
        Optional<Room> result = readAll().stream()
                .filter(room -> room.getId() != null && room.getId() == id)
                .findFirst();
        if (result.isEmpty()) {
            log.warn("getRecordById[1]: record not found, id = " + id);
        } else {
            log.debug("getRecordById[2]: record found, name = " + result.get().getName());
        }
        return result;
    }

    @Override
    public List<Room> getAllRecords() {
        log.debug("getAllRecords[0]: start");
        return readAll();
    }

    @Override
    public long uploadFile(String fileName) {
        log.debug("uploadFile[0]: start, fileName = " + fileName);
        checkNotNull(fileName, Constants.ARGUMENT_FILE_NAME);
        Path path = toPath(fileName);
        if (Files.isDirectory(path)) {
            String message = String.format(Constants.ERROR_NOT_A_FILE, fileName);
            log.error("uploadFile[1]: " + message);
            throw new DataSourceException(message);
        }
        if (Files.exists(path) && !Files.isReadable(path)) {
            String message = String.format(Constants.ERROR_FILE_NOT_READABLE, fileName);
            log.error("uploadFile[2]: " + message);
            throw new DataSourceException(message);
        }
        FileInputStream stream = null;
        try {
            stream = new FileInputStream(path.toFile());
            long size = stream.readAllBytes().length;
            log.info("uploadFile[3]: file loaded, bytes = " + size);
            return size;
        } catch (FileNotFoundException e) {
            String message = String.format(Constants.ERROR_FILE_NOT_FOUND, fileName);
            log.error("uploadFile[4]: " + message + ": " + e.getMessage());
            throw new DataSourceException(message, e);
        } catch (IOException e) {
            String message = String.format(Constants.ERROR_IO, fileName);
            log.error("uploadFile[5]: " + message + ": " + e.getMessage());
            throw new DataSourceException(message, e);
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                    log.debug("uploadFile[6]: stream closed");
                } catch (IOException e) {
                    log.error("uploadFile[7]: " + String.format(Constants.ERROR_CLOSE_FILE, fileName) + ": " + e.getMessage());
                }
            }
        }
    }

    private DataSourceException ruleViolation(int record, String field, Object value) {
        String message = String.format(Constants.ERROR_RECORD_VALUE, record, field, value);
        log.error("ruleViolation[0]: " + message);
        return new DataSourceException(message);
    }

    @Override
    public int validateRecords() {
        log.debug("validateRecords[0]: start, file = " + filePath);
        List<Room> rooms = readAll();
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            int record = i + 1;
            if (room.getId() == null || room.getId() <= 0) {
                throw ruleViolation(record, Constants.ROOM_FIELD_ID, room.getId());
            }
            if (!ids.add(room.getId())) {
                String message = String.format(Constants.ERROR_DUPLICATE_ID, record, Constants.ROOM_FIELD_ID, room.getId());
                log.error("validateRecords[1]: " + message);
                throw new DataSourceException(message);
            }
            if (room.getName() == null || room.getName().isBlank()) {
                throw ruleViolation(record, Constants.ROOM_FIELD_NAME, room.getName());
            }
            if (room.getCapacity() <= 0) {
                throw ruleViolation(record, Constants.ROOM_FIELD_CAPACITY, room.getCapacity());
            }
            if (room.getHourlyRate() == null || room.getHourlyRate().signum() < 0) {
                throw ruleViolation(record, Constants.ROOM_FIELD_HOURLY_RATE, room.getHourlyRate());
            }
            if (room.getStatus() == null) {
                throw ruleViolation(record, Constants.ROOM_FIELD_STATUS, room.getStatus());
            }
            log.debug("validateRecords[2]: record " + record + " is valid, id = " + room.getId());
        }
        log.info("validateRecords[3]: all records are valid, count = " + rooms.size());
        return rooms.size();
    }

    @Override
    public void validateRecordCount(int expectedCount) {
        log.debug("validateRecordCount[0]: start, expected = " + expectedCount);
        if (expectedCount < 0) {
            String message = String.format(Constants.ERROR_NEGATIVE_COUNT, expectedCount);
            log.error("validateRecordCount[1]: " + message);
            throw new DataSourceException(message);
        }
        int actual = readAll().size();
        if (actual != expectedCount) {
            String message = String.format(Constants.ERROR_RECORD_COUNT, filePath, expectedCount, actual);
            log.error("validateRecordCount[2]: " + message);
            throw new DataSourceException(message);
        }
        log.info("validateRecordCount[3]: record count is correct: " + actual);
    }
}