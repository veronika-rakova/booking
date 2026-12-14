package ru.sfedu.booking.repository;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.simpleframework.xml.ElementList;
import org.simpleframework.xml.ElementMap;
import org.simpleframework.xml.Root;
import org.simpleframework.xml.core.Persister;
import org.simpleframework.xml.stream.Format;

import ru.sfedu.booking.Constants;

public class XmlRecordStore extends FileRecordStore {

    @Root(name = Constants.XML_TABLE_ROOT)
    private static class Table {
        @ElementList(entry = Constants.XML_ROW_ELEMENT, inline = true, required = false)
        private List<Row> rows = new ArrayList<>();
    }

    @Root(name = Constants.XML_ROW_ELEMENT)
    private static class Row {
        @ElementMap(entry = Constants.XML_FIELD_ELEMENT, key = Constants.XML_FIELD_NAME, attribute = true,
                inline = true, required = false)
        private Map<String, String> fields = new LinkedHashMap<>();
    }

    private final Persister persister = new Persister(new Format(Constants.XML_PROLOG));

    public XmlRecordStore(Path file) {
        super(file);
    }

    @Override
    protected List<Map<String, Object>> read(Path source) throws Exception {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Row row : persister.read(Table.class, source.toFile()).rows) {
            rows.add(new LinkedHashMap<>(row.fields));
        }
        return rows;
    }

    @Override
    protected void write(Path target, List<Map<String, Object>> rows) throws Exception {
        Table table = new Table();
        for (Map<String, Object> source : rows) {
            Row row = new Row();
            for (Map.Entry<String, Object> field : source.entrySet()) {
                if (field.getValue() != null) {
                    row.fields.put(field.getKey(), String.valueOf(field.getValue()));
                }
            }
            table.rows.add(row);
        }
        persister.write(table, target.toFile());
    }
}