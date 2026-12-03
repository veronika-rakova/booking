package ru.sfedu.booking.repository;

import java.util.List;
import java.util.Optional;

public interface MongoRepository<T, ID> {

    boolean save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean deleteById(ID id);

    long count();
}