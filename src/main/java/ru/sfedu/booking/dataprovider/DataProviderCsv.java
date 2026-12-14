package ru.sfedu.booking.dataprovider;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.log4j.Logger;

import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvValidationException;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.rooms.Room;

public class DataProviderCsv extends AbstractFileDataProvider {

    private static final Logger log = Logger.getLogger(DataProviderCsv.class);

    private static final String[] HEADER = {
            Constants.ROOM_FIELD_ID,
            Constants.ROOM_FIELD_NAME,
            Constants.ROOM_FIELD_DESCRIPTION,
            Constants.ROOM_FIELD_CAPACITY,
            Constants.ROOM_FIELD_FLOOR,
            Constants.ROOM_FIELD_BUILDING,
            Constants.ROOM_FIELD_HOURLY_RATE,
            Constants.ROOM_FIELD_STATUS,
            Constants.ROOM_FIELD_AREA_SQM,
            Constants.ROOM_FIELD_HAS_PROJECTOR,
            Constants.ROOM_FIELD_HAS_WHITEBOARD,
            Constants.ROOM_FIELD_CREATED_AT
    };

    public DataProviderCsv() {
        super(pathFromConfig(Constants.DATA_CSV_PATH));
        log.debug("DataProviderCsv[0]: created with path from configuration");
    }

    public DataProviderCsv(String filePath) {
        super(toPath(filePath));
        log.debug("DataProviderCsv[1]: created with path " + filePath);
    }

    @Override
    protected List<Room> readRecords(Path file) throws IOException {
        log.debug("readRecords[0]: start, file = " + file);
        try (CSVReader reader = new CSVReader(Files.newBufferedReader(file, StandardCharsets.UTF_8))) {
            String[] header = reader.readNext();
            if (header == null || !Arrays.equals(HEADER, header)) {
                String message = String.format(Constants.ERROR_FORMAT, file, Arrays.toString(header));
                log.error("readRecords[1]: wrong header: " + message);
                throw new DataSourceException(message);
            }
            List<Room> rooms = new ArrayList<>();
            String[] row;
            int record = 0;
            while ((row = reader.readNext()) != null) {
                if (row.length == 1 && row[0].isBlank()) {
                    log.debug("readRecords[2]: empty line skipped");
                    continue;
                }
                record++;
                rooms.add(toRoom(file, row, record));
            }
            log.debug("readRecords[3]: records read = " + rooms.size());
            return rooms;
        } catch (CsvValidationException e) {
            String message = String.format(Constants.ERROR_FORMAT, file, e.getMessage());
            log.error("readRecords[4]: " + message);
            throw new DataSourceException(message, e);
        }
    }

    @Override
    protected void writeRecords(Path file, List<Room> rooms) throws IOException {
        log.debug("writeRecords[0]: start, file = " + file + ", records = " + rooms.size());
        try (CSVWriter writer = new CSVWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            writer.writeNext(HEADER);
            for (Room room : rooms) {
                writer.writeNext(toRow(room));
            }
        }
        log.debug("writeRecords[1]: file written");
    }

    private String[] toRow(Room room) {
        return new String[]{
                RoomFields.format(room.getId()),
                RoomFields.format(room.getName()),
                RoomFields.format(room.getDescription()),
                RoomFields.format(room.getCapacity()),
                RoomFields.format(room.getFloor()),
                RoomFields.format(room.getBuilding()),
                RoomFields.format(room.getHourlyRate()),
                RoomFields.format(room.getStatus()),
                RoomFields.format(room.getAreaSqm()),
                RoomFields.format(room.hasProjector()),
                RoomFields.format(room.hasWhiteboard()),
                RoomFields.format(room.getCreatedAt())
        };
    }

    private Room toRoom(Path file, String[] row, int record) {
        if (row.length != HEADER.length) {
            String message = String.format(Constants.ERROR_FORMAT, file,
                    String.format(Constants.ERROR_COLUMN_COUNT, record, HEADER.length, row.length));
            log.error("toRoom[0]: " + message);
            throw new DataSourceException(message);
        }
        Room room = new Room();
        room.setId(RoomFields.parseLong(row[0], record, Constants.ROOM_FIELD_ID));
        room.setName(RoomFields.parseText(row[1]));
        room.setDescription(RoomFields.parseText(row[2]));
        room.setCapacity(RoomFields.parseInt(row[3], record, Constants.ROOM_FIELD_CAPACITY));
        room.setFloor(RoomFields.parseInt(row[4], record, Constants.ROOM_FIELD_FLOOR));
        room.setBuilding(RoomFields.parseText(row[5]));
        room.setHourlyRate(RoomFields.parseDecimal(row[6], record, Constants.ROOM_FIELD_HOURLY_RATE));
        room.setStatus(RoomFields.parseStatus(row[7], record, Constants.ROOM_FIELD_STATUS));
        room.setAreaSqm(RoomFields.parseDouble(row[8], record, Constants.ROOM_FIELD_AREA_SQM));
        room.setHasProjector(RoomFields.parseBoolean(row[9], record, Constants.ROOM_FIELD_HAS_PROJECTOR));
        room.setHasWhiteboard(RoomFields.parseBoolean(row[10], record, Constants.ROOM_FIELD_HAS_WHITEBOARD));
        room.setCreatedAt(RoomFields.parseDateTime(row[11], record, Constants.ROOM_FIELD_CREATED_AT));
        return room;
    }
}