package ru.sfedu.booking.repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriter;
import com.opencsv.RFC4180Parser;
import com.opencsv.RFC4180ParserBuilder;
import com.opencsv.enums.CSVReaderNullFieldIndicator;
import com.opencsv.exceptions.CsvValidationException;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.exception.DataSourceException;

public class CsvRecordStore extends FileRecordStore {

    public CsvRecordStore(Path file) {
        super(file);
    }

    @Override
    protected List<Map<String, Object>> read(Path source) throws IOException, CsvValidationException {
        RFC4180Parser parser = new RFC4180ParserBuilder()
                .withFieldAsNull(CSVReaderNullFieldIndicator.EMPTY_SEPARATORS).build();
        List<Map<String, Object>> rows = new ArrayList<>();
        try (CSVReader reader = new CSVReaderBuilder(Files.newBufferedReader(source, StandardCharsets.UTF_8))
                .withCSVParser(parser).build()) {
            String[] header = reader.readNext();
            String[] values = reader.readNext();
            while (header != null && values != null) {
                rows.add(toRow(header, values, rows.size() + 1));
                values = reader.readNext();
            }
        }
        return rows;
    }

    private Map<String, Object> toRow(String[] header, String[] values, int record) {
        if (values.length != header.length) {
            throw new DataSourceException(
                    String.format(Constants.ERROR_COLUMN_COUNT, record, header.length, values.length));
        }
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < header.length; i++) {
            row.put(header[i], values[i]);
        }
        return row;
    }

    @Override
    protected void write(Path target, List<Map<String, Object>> rows) throws IOException {
        Set<String> header = new LinkedHashSet<>();
        rows.forEach(row -> header.addAll(row.keySet()));
        try (CSVWriter writer = new CSVWriter(Files.newBufferedWriter(target, StandardCharsets.UTF_8))) {
            writer.writeNext(header.toArray(new String[0]));
            for (Map<String, Object> row : rows) {
                List<String> values = new ArrayList<>();
                for (String field : header) {
                    values.add(row.get(field) == null ? null : String.valueOf(row.get(field)));
                }
                writer.writeNext(values.toArray(new String[0]));
            }
        }
    }
}