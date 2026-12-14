package ru.sfedu.booking.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;

public abstract class FileRecordStore extends RecordStore {

    private static final Logger log = Logger.getLogger(FileRecordStore.class);

    private final Path file;

    protected FileRecordStore(Path file) {
        this.file = file.toAbsolutePath();
    }

    protected abstract List<Map<String, Object>> read(Path source) throws Exception;

    protected abstract void write(Path target, List<Map<String, Object>> rows) throws Exception;

    @Override
    protected List<Map<String, Object>> load() {
        if (Files.notExists(file)) {
            log.debug("load[0]: file does not exist yet: " + file);
            return new ArrayList<>();
        }
        try {
            List<Map<String, Object>> rows = read(file);
            log.debug("load[1]: file = " + file + ", rows = " + rows.size());
            return rows;
        } catch (Exception e) {
            throw failure("load", e);
        }
    }

    @Override
    protected void save(List<Map<String, Object>> newRows) {
        Path temporary = file.resolveSibling(file.getFileName() + Constants.TEMP_EXTENSION);
        try {
            Files.createDirectories(file.getParent());
            write(temporary, newRows);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            log.debug("save[0]: file = " + file + ", rows = " + newRows.size());
        } catch (Exception e) {
            throw failure("save", e);
        }
    }

    private DataSourceException failure(String operation, Exception cause) {
        String message = cause instanceof IOException
                ? String.format(Constants.ERROR_IO, file)
                : String.format(Constants.ERROR_FORMAT, file, cause.getMessage());
        log.error("failure[0]: " + operation + ": " + message + ": " + cause.getMessage());
        return new DataSourceException(message, cause);
    }
}