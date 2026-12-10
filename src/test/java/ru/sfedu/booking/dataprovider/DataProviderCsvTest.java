package ru.sfedu.booking.dataprovider;

public class DataProviderCsvTest extends DataProviderTestBase {

    @Override
    protected IDataProvider createProvider(String path) {
        return new DataProviderCsv(path);
    }

    @Override
    protected IDataProvider createDefaultProvider() {
        return new DataProviderCsv();
    }

    @Override
    protected String getFileName() {
        return "rooms.csv";
    }

    @Override
    protected String getDefaultPath() {
        return "data/rooms.csv";
    }
}