package ru.sfedu.booking.dataprovider;

public class DataProviderXmlTest extends DataProviderTestBase {

    @Override
    protected IDataProvider createProvider(String path) {
        return new DataProviderXml(path);
    }

    @Override
    protected IDataProvider createDefaultProvider() {
        return new DataProviderXml();
    }

    @Override
    protected String getFileName() {
        return "rooms.xml";
    }

    @Override
    protected String getDefaultPath() {
        return "data/rooms.xml";
    }
}