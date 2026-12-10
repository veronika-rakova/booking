package ru.sfedu.booking.dataprovider;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;

public abstract class ErrorHandlingTestBase {

    protected static final String[] COLUMNS = {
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

    private static final int CAPACITY = 3;
    private static final int HOURLY_RATE = 6;
    private static final int STATUS = 7;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    protected abstract IDataProvider createProvider(String path);

    protected abstract String getFileName();

    protected abstract String toFileContent(List<String[]> rows);

    protected abstract String brokenContent();

    private List<String[]> validRows() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"1", "Синяя", "Переговорная", "10", "2", "Корпус А", "1000.00", "AVAILABLE",
                "25.5", "true", "false", "2026-12-01 09:00:00"});
        rows.add(new String[]{"2", "Зелёная", "Учебный класс", "20", "3", "Корпус Б", "1500.50", "MAINTENANCE",
                "40.0", "false", "true", "2026-12-02 10:30:00"});
        return rows;
    }

    private List<String[]> rowsWithSecondValue(int column, String value) {
        List<String[]> rows = validRows();
        rows.get(1)[column] = value;
        return rows;
    }

    private IDataProvider providerFor(String content) throws IOException {
        Path file = folder.getRoot().toPath().resolve(getFileName());
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return createProvider(file.toString());
    }

    @Test
    public void testUploadExistingFile() throws IOException {
        IDataProvider provider = providerFor(toFileContent(validRows()));
        long bytes = provider.uploadFile(provider.getFilePath());
        System.out.println(getClass().getSimpleName() + " uploaded bytes: " + bytes);
        Assert.assertTrue(bytes > 0);
    }

    @Test(expected = DataSourceException.class)
    public void testUploadMissingFile() throws IOException {
        IDataProvider provider = providerFor(toFileContent(validRows()));
        provider.uploadFile(folder.getRoot().toPath().resolve("missing-" + getFileName()).toString());
    }

    @Test(expected = DataSourceException.class)
    public void testUploadDirectory() throws IOException {
        IDataProvider provider = providerFor(toFileContent(validRows()));
        provider.uploadFile(folder.getRoot().toString());
    }

    @Test
    public void testValidateCorrectValues() throws IOException {
        IDataProvider provider = providerFor(toFileContent(validRows()));
        int count = provider.validateRecords();
        System.out.println(getClass().getSimpleName() + " valid records: " + count);
        Assert.assertEquals(2, count);
    }

    @Test(expected = DataSourceException.class)
    public void testValidateNotNumericCapacity() throws IOException {
        providerFor(toFileContent(rowsWithSecondValue(CAPACITY, "много"))).validateRecords();
    }

    @Test(expected = DataSourceException.class)
    public void testValidateNegativePrice() throws IOException {
        providerFor(toFileContent(rowsWithSecondValue(HOURLY_RATE, "-5.00"))).validateRecords();
    }

    @Test(expected = DataSourceException.class)
    public void testValidateUnknownStatus() throws IOException {
        providerFor(toFileContent(rowsWithSecondValue(STATUS, "OPEN"))).validateRecords();
    }

    @Test(expected = DataSourceException.class)
    public void testValidateDuplicateId() throws IOException {
        providerFor(toFileContent(rowsWithSecondValue(0, "1"))).validateRecords();
    }

    @Test(expected = DataSourceException.class)
    public void testValidateBrokenFile() throws IOException {
        providerFor(brokenContent()).validateRecords();
    }

    @Test(expected = DataSourceException.class)
    public void testValidateEmptyFile() throws IOException {
        providerFor("").validateRecords();
    }

    @Test
    public void testValidateRecordCountCorrect() throws IOException {
        IDataProvider provider = providerFor(toFileContent(validRows()));
        provider.validateRecordCount(2);
        System.out.println(getClass().getSimpleName() + " record count is 2 as expected");
    }

    @Test(expected = DataSourceException.class)
    public void testValidateRecordCountWrong() throws IOException {
        providerFor(toFileContent(validRows())).validateRecordCount(3);
    }

    @Test
    public void testExceptionMessageAndCause() throws IOException {
        IDataProvider provider = providerFor(toFileContent(rowsWithSecondValue(HOURLY_RATE, "-5.00")));
        String missing = folder.getRoot().toPath().resolve("missing-" + getFileName()).toString();

        DataSourceException uploadError = Assert.assertThrows(DataSourceException.class,
                () -> provider.uploadFile(missing));
        System.out.println(getClass().getSimpleName() + " upload error: " + uploadError.getMessage()
                + ", cause: " + uploadError.getCause());
        Assert.assertTrue(uploadError.getMessage().contains(missing));
        Assert.assertTrue(uploadError.getCause() instanceof FileNotFoundException);

        DataSourceException valueError = Assert.assertThrows(DataSourceException.class, provider::validateRecords);
        System.out.println(getClass().getSimpleName() + " value error: " + valueError.getMessage());
        Assert.assertTrue(valueError.getMessage().contains("Record 2"));
        Assert.assertTrue(valueError.getMessage().contains(Constants.ROOM_FIELD_HOURLY_RATE));

        DataSourceException countError = Assert.assertThrows(DataSourceException.class,
                () -> provider.validateRecordCount(5));
        System.out.println(getClass().getSimpleName() + " count error: " + countError.getMessage());
        Assert.assertTrue(countError.getMessage().contains("expected 5 records, found 2"));
    }
}