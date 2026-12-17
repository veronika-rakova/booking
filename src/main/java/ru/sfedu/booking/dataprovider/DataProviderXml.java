package ru.sfedu.booking.dataprovider;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;
import org.simpleframework.xml.Serializer;
import org.simpleframework.xml.core.Persister;
import org.simpleframework.xml.stream.Format;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.dataprovider.xml.RoomXml;
import ru.sfedu.booking.dataprovider.xml.RoomXmlMapper;
import ru.sfedu.booking.dataprovider.xml.RoomsXml;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.rooms.Room;

public class DataProviderXml extends AbstractFileDataProvider {

    private static final Logger log = Logger.getLogger(DataProviderXml.class);

    private final Serializer serializer = new Persister(new Format(Constants.XML_PROLOG));

    public DataProviderXml() {
        super(pathFromConfig(Constants.DATA_XML_PATH));
        log.debug("DataProviderXml[0]: created with path from configuration");
    }

    public DataProviderXml(String filePath) {
        super(toPath(filePath));
        log.debug("DataProviderXml[1]: created with path " + filePath);
    }

    @Override
    protected List<Room> readRecords(Path file) throws IOException {
        log.debug("readRecords[0]: start, file = " + file);
        RoomsXml root;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            root = serializer.read(RoomsXml.class, reader);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            String message = String.format(Constants.ERROR_FORMAT, file, e.getMessage());
            log.error("readRecords[1]: " + message);
            throw new DataSourceException(message, e);
        }
        List<RoomXml> items = root.getRooms() == null ? new ArrayList<>() : root.getRooms();
        List<Room> rooms = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            rooms.add(toRoom(file, items.get(i), i + 1));
        }
        log.debug("readRecords[2]: records read = " + rooms.size());
        return rooms;
    }

    private Room toRoom(Path file, RoomXml item, int record) {
        try {
            return RoomXmlMapper.toRoom(item, record);
        } catch (RuntimeException e) {
            String message = String.format(Constants.ERROR_FORMAT, file, e.getMessage());
            log.error("toRoom[0]: " + message);
            throw new DataSourceException(message, e);
        }
    }

    @Override
    protected void writeRecords(Path file, List<Room> rooms) throws IOException {
        log.debug("writeRecords[0]: start, file = " + file + ", records = " + rooms.size());
        RoomsXml root = new RoomsXml();
        root.setRooms(rooms.stream().map(RoomXmlMapper::toXml).collect(Collectors.toList()));
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            serializer.write(root, writer);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            String message = String.format(Constants.ERROR_FORMAT, file, e.getMessage());
            log.error("writeRecords[1]: " + message);
            throw new DataSourceException(message, e);
        }
        log.debug("writeRecords[2]: file written");
    }
}