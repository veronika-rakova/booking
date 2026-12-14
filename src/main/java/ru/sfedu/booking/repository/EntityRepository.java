package ru.sfedu.booking.repository;

import java.util.List;
import java.util.Optional;

public interface EntityRepository<T, ID> {

    boolean create(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    List<T> findByField(String field, Object value);

    boolean update(T entity);

    boolean deleteById(ID id);

    long count();
}