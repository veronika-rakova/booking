package ru.sfedu.booking;

import java.io.File;

import org.junit.Assert;
import org.junit.Test;

public class BookingClientTest {

    @Test
    public void testLogBasicSystemInfo() {
        BookingClient client = new BookingClient();
        client.logBasicSystemInfo();

        File logFile = new File("logs/booking.log");
        System.out.println("Log file path: " + logFile.getAbsolutePath());
        System.out.println("Log file exists: " + logFile.exists());
        System.out.println("Log file size (bytes): " + logFile.length());

        Assert.assertTrue("Log file logs/booking.log was not created", logFile.exists());
        Assert.assertTrue("Log file logs/booking.log is empty", logFile.length() > 0);
    }
}