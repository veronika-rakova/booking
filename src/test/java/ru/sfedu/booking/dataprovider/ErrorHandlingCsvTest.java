package ru.sfedu.booking.dataprovider;

import java.util.List;
import java.util.stream.Collectors;

public class ErrorHandlingCsvTest extends ErrorHandlingTestBase {

    @Override
    protected IDataProvider createProvider(String path) {
        return new DataProviderCsv(path);
    }

    @Override
    protected String getFileName() {
        return "rooms.csv";
    }

    @Override
    protected String toFileContent(List<String[]> rows) {
        String header = String.join(",", COLUMNS);
        String body = rows.stream().map(row -> String.join(",", row)).collect(Collectors.joining("\n"));
        return header + "\n" + body + "\n";
    }

    @Override
    protected String brokenContent() {
        return "это не файл с помещениями\n1;Синяя;10\n";
    }
}