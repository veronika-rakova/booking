package ru.sfedu.booking.repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import ru.sfedu.booking.BookingClient;
import ru.sfedu.booking.Constants;
import ru.sfedu.booking.TestEntities;
import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.rooms.Room;

public class ReadErrorsTest {

    private static final LocalDate DAY = TestEntities.NOW.toLocalDate();

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private void assertEmpty(BookingClient api) {
        Assert.assertTrue(api.rooms().findAll().isEmpty());
        Assert.assertTrue(api.rooms().findByField(Constants.FIELD_NAME, "Синяя").isEmpty());
        Assert.assertFalse(api.rooms().findById(1L).isPresent());
        Assert.assertTrue(api.getAvailableRooms().isEmpty());
        Assert.assertTrue(api.getBookingHistory(1L).isEmpty());
        Assert.assertTrue(api.getRoomStatistics().isEmpty());
        Assert.assertFalse(api.getAverageRating(1L).isPresent());
    }

    private void assertFails(BookingClient api) {
        Assert.assertThrows(DataSourceException.class, () -> api.rooms().findAll());
        Assert.assertThrows(DataSourceException.class, () -> api.rooms().findByField(Constants.FIELD_NAME, "Синяя"));
        Assert.assertThrows(DataSourceException.class, () -> api.rooms().findById(1L));
        Assert.assertThrows(DataSourceException.class, () -> api.rooms().delete(1L));
        Assert.assertThrows(DataSourceException.class, api::getAvailableRooms);
        Assert.assertThrows(DataSourceException.class, api::getRoomStatistics);
        Assert.assertThrows(DataSourceException.class, api::getDateStatistics);
        Assert.assertThrows(DataSourceException.class, api::getPaymentStatistics);
        Assert.assertThrows(DataSourceException.class, () -> api.getAverageRating(1L));
        Assert.assertThrows(DataSourceException.class, () -> api.getRoomInfo(1L));
        Assert.assertThrows(DataSourceException.class, () -> api.completeFinishedBookings(TestEntities.NOW));
        Assert.assertThrows(DataSourceException.class, () -> api.sendReminders(TestEntities.NOW));
        Assert.assertThrows(DataSourceException.class,
                () -> api.createPromoCode("SALE", 10, DAY, DAY.plusDays(1)));
    }

    @Test
    public void testClosedDatabase() {
        JdbcConnection connection = TestJdbc.connectOrSkip(StorageType.HSQL);
        BookingClient api = new BookingClient(DataStorage.jdbc(connection));
        assertEmpty(api);
        connection.close();
        assertFails(api);
        Assert.assertThrows(DataSourceException.class, () -> api.getBookingHistory(1L));
        Assert.assertThrows(DataSourceException.class, () -> api.exportHistoryToFile(1L, "history.csv"));
        Assert.assertThrows(DataSourceException.class, () -> api.getNotifications(1L));
    }

    @Test
    public void testBrokenFiles() throws IOException {
        Path directory = folder.getRoot().toPath();
        BookingClient csv = new BookingClient(DataStorage.csv(directory));
        BookingClient xml = new BookingClient(DataStorage.xml(directory));
        assertEmpty(csv);
        assertEmpty(xml);
        Files.write(directory.resolve("rooms.csv"), "\"id\",\"name\"\n\"1\"\n".getBytes(StandardCharsets.UTF_8));
        Files.write(directory.resolve("rooms.xml"), "<table><row>".getBytes(StandardCharsets.UTF_8));
        assertReadFails(csv);
        assertReadFails(xml);
    }

    private void assertReadFails(BookingClient api) {
        Assert.assertThrows(DataSourceException.class, () -> api.rooms().findAll());
        Assert.assertThrows(DataSourceException.class, () -> api.rooms().findById(1L));
        Assert.assertThrows(DataSourceException.class, api::getAvailableRooms);
    }

    @Test
    public void testFindByIdReadsOnlyNeededTables() throws SQLException {
        try (JdbcConnection connection = TestJdbc.connectOrSkip(StorageType.HSQL)) {
            BookingClient api = new BookingClient(DataStorage.jdbc(connection));
            Room room = new TestEntities(api).savedOpenRoom();
            try (Statement statement = connection.getConnection().createStatement()) {
                statement.execute("DROP TABLE reviews");
            }
            Assert.assertEquals(7, api.rooms().findById(room.getId()).orElseThrow().getSlots().size());
            Assert.assertEquals(7, api.getRoomInfo(room.getId()).orElseThrow().getSlots().size());
            Assert.assertFalse(api.rooms().findById(999L).isPresent());
            Assert.assertThrows(DataSourceException.class, () -> api.rooms().findAll());
        }
    }
}