package ru.sfedu.booking;

import java.time.LocalDate;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.repository.StorageType;

public class MainTest {

    private static final String START = LocalDate.now().plusDays(2) + "T10:00";

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private TestConfig config;

    @Before
    public void setUp() {
        config = new TestConfig().withoutMongo().with(Constants.STORAGE_FILES_PATH, folder.getRoot().getPath());
    }

    private int run(String... args) {
        return Main.run(config, args);
    }

    @Test
    public void testFullScenario() {
        Assert.assertEquals(Main.DONE, run("csv", "registerClient", "anna@example.com", "Анна"));
        Assert.assertEquals(Main.DONE, run("csv", "addRoom", "Синяя", "10", "1000.00"));
        Assert.assertEquals(Main.DONE, run("csv", "rooms"));
        Assert.assertEquals(Main.DONE, run("csv", "createBooking", "1", "1", START, "2", "4"));
        Assert.assertEquals(Main.DONE, run("CSV", "payBooking", "1", "CARD"));
        Assert.assertEquals(Main.DONE, run("csv", "bookings", "1"));
        Assert.assertEquals(Main.DONE, run("csv", "statistics"));
        Assert.assertEquals(Main.DONE, run("csv", "cancelBooking", "1", "Перенос"));
        Assert.assertEquals(Main.DONE, run("csv", "history"));
        try (BookingClient api = new BookingClient(config, StorageType.CSV)) {
            List<Booking> bookings = api.getBookingHistory(1L);
            Assert.assertEquals(BookingStatus.CANCELLED, bookings.get(0).getStatus());
        }
    }

    @Test
    public void testDeleteRoom() {
        run("xml", "addRoom", "Синяя", "10", "1000.00");
        Assert.assertEquals(Main.DONE, run("xml", "deleteRoom", "1"));
        Assert.assertEquals(Main.REFUSED, run("xml", "deleteRoom", "1"));
    }

    @Test
    public void testRefusal() {
        Assert.assertEquals(Main.REFUSED, run("csv", "registerClient", "wrong email", "Анна"));
        Assert.assertEquals(Main.REFUSED, run("csv", "payBooking", "1", "CARD"));
    }

    @Test
    public void testWrongCommand() {
        Assert.assertEquals(Main.WRONG_COMMAND, run());
        Assert.assertEquals(Main.WRONG_COMMAND, run("csv"));
        Assert.assertEquals(Main.WRONG_COMMAND, run("oracle", "rooms"));
        Assert.assertEquals(Main.WRONG_COMMAND, run("csv", "dropAll"));
        Assert.assertEquals(Main.WRONG_COMMAND, run("csv", "deleteRoom", "first"));
        Assert.assertEquals(Main.WRONG_COMMAND, run("csv", "createBooking", "1", "1", "tomorrow", "2", "4"));
        Assert.assertEquals(Main.WRONG_COMMAND, run("csv", "addRoom", "Синяя"));
    }

    @Test
    public void testStorageIsNotAvailable() {
        Assert.assertEquals(Main.STORAGE_FAILURE, run("mongo", "rooms"));
        config.with(Constants.STORAGE_FILES_PATH, null);
        Assert.assertEquals(Main.STORAGE_FAILURE, run("csv", "rooms"));
    }
}