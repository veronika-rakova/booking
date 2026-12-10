package ru.sfedu.booking.dataprovider;

import java.util.List;

public class ErrorHandlingXmlTest extends ErrorHandlingTestBase {

    @Override
    protected IDataProvider createProvider(String path) {
        return new DataProviderXml(path);
    }

    @Override
    protected String getFileName() {
        return "rooms.xml";
    }

    @Override
    protected String toFileContent(List<String[]> rows) {
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<rooms>\n");
        for (String[] row : rows) {
            xml.append("  <room>\n");
            for (int i = 0; i < COLUMNS.length; i++) {
                xml.append("    <").append(COLUMNS[i]).append('>')
                        .append(row[i])
                        .append("</").append(COLUMNS[i]).append(">\n");
            }
            xml.append("  </room>\n");
        }
        return xml.append("</rooms>\n").toString();
    }

    @Override
    protected String brokenContent() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<rooms>\n  <room>\n    <id>1</id>\n";
    }
}