package ru.sfedu.booking.dataprovider;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import ru.sfedu.booking.BookingClient;
import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.repository.DataStorage;

public class XmlWrongValuesTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private Path file;
    private Map<String, String> fields;

    @Before
    public void setUp() {
        file = folder.getRoot().toPath().resolve("rooms.xml");
        fields = new LinkedHashMap<>();
        fields.put(Constants.ROOM_FIELD_ID, "1");
        fields.put(Constants.ROOM_FIELD_NAME, "Синяя");
        fields.put(Constants.ROOM_FIELD_CAPACITY, "10");
        fields.put(Constants.ROOM_FIELD_FLOOR, "2");
        fields.put(Constants.ROOM_FIELD_HOURLY_RATE, "1000.00");
        fields.put(Constants.ROOM_FIELD_STATUS, "AVAILABLE");
        fields.put(Constants.ROOM_FIELD_AREA_SQM, "25.5");
        fields.put(Constants.ROOM_FIELD_HAS_PROJECTOR, "true");
        fields.put(Constants.ROOM_FIELD_HAS_WHITEBOARD, "false");
        fields.put(Constants.ROOM_FIELD_CREATED_AT, "");
    }

    private DataSourceException readWith(String field, String value) throws IOException {
        Map<String, String> changed = new LinkedHashMap<>(fields);
        changed.put(field, value);
        write(changed);
        return Assert.assertThrows(field + " = " + value, DataSourceException.class,
                () -> new DataProviderXml(file.toString()).getAllRecords());
    }

    private void write(Map<String, String> values) throws IOException {
        StringBuilder xml = new StringBuilder("<rooms><room>");
        for (Map.Entry<String, String> field : values.entrySet()) {
            if (field.getValue() != null) {
                xml.append('<').append(field.getKey()).append('>').append(field.getValue())
                        .append("</").append(field.getKey()).append('>');
            }
        }
        Files.write(file, xml.append("</room></rooms>").toString().getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void testCorrectFile() throws IOException {
        write(fields);
        List<Room> rooms = new DataProviderXml(file.toString()).getAllRecords();
        Assert.assertEquals(1, rooms.size());
        Assert.assertEquals("Синяя", rooms.get(0).getName());
        Assert.assertNull(rooms.get(0).getCreatedAt());
    }

    @Test
    public void testWrongValues() throws IOException {
        Map<String, List<String>> wrong = new LinkedHashMap<>();
        wrong.put(Constants.ROOM_FIELD_ID, List.of("first", "1.5", "99999999999999999999"));
        wrong.put(Constants.ROOM_FIELD_CAPACITY, List.of("ten", "", "3000000000"));
        wrong.put(Constants.ROOM_FIELD_FLOOR, List.of("second"));
        wrong.put(Constants.ROOM_FIELD_HOURLY_RATE, List.of("1000,00"));
        wrong.put(Constants.ROOM_FIELD_STATUS, List.of("BROKEN", "available"));
        wrong.put(Constants.ROOM_FIELD_AREA_SQM, List.of("NaN", "Infinity", "big", ""));
        wrong.put(Constants.ROOM_FIELD_HAS_PROJECTOR, List.of("yes", ""));
        wrong.put(Constants.ROOM_FIELD_CREATED_AT, List.of("yesterday"));
        for (Map.Entry<String, List<String>> field : wrong.entrySet()) {
            for (String value : field.getValue()) {
                String message = readWith(field.getKey(), value).getMessage();
                Assert.assertTrue(message, message.contains(file.getFileName().toString()));
                Assert.assertTrue(message, message.contains("Record 1"));
                Assert.assertTrue(message, message.contains(field.getKey()));
            }
        }
    }

    @Test
    public void testMissingAndUnknownElements() throws IOException {
        Assert.assertNotNull(readWith(Constants.ROOM_FIELD_CAPACITY, null).getMessage());
        Assert.assertNotNull(readWith("color", "blue").getMessage());
    }

    @Test
    public void testWrongFileIsNotOverwritten() throws IOException {
        readWith(Constants.ROOM_FIELD_STATUS, "BROKEN");
        byte[] before = Files.readAllBytes(file);
        Room room = new Room();
        room.setName("Новая");
        Assert.assertThrows(DataSourceException.class, () -> new DataProviderXml(file.toString()).saveRecord(room));
        Assert.assertArrayEquals(before, Files.readAllBytes(file));
    }

    @Test
    public void testXmlStorageRows() throws IOException {
        BookingClient api = new BookingClient(DataStorage.xml(folder.getRoot().toPath()));
        for (String row : List.of("<field name=\"name\">Без id</field>",
                "<field name=\"id\">first</field>",
                "<field name=\"id\">1</field><field name=\"capacity\">ten</field>",
                "<field name=\"id\">1</field><field name=\"status\">BROKEN</field>")) {
            Files.write(file, ("<table><row>" + row + "</row></table>").getBytes(StandardCharsets.UTF_8));
            Assert.assertThrows(row, DataSourceException.class, () -> api.rooms().findAll());
        }
    }
}