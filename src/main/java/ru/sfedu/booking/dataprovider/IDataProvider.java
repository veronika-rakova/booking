package ru.sfedu.booking.dataprovider;

import java.util.List;
import java.util.Optional;

import ru.sfedu.booking.model.rooms.Room;

public interface IDataProvider {

    String getFilePath();

    void initDataSource();

    Room saveRecord(Room room);

    boolean deleteRecord(Room room);

    Optional<Room> getRecordById(long id);

    List<Room> getAllRecords();

    long uploadFile(String fileName);

    int validateRecords();

    void validateRecordCount(int expectedCount);
}