package ru.sfedu.booking.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.history.HistoryContent;

public class BreakableHistory implements EntityRepository<HistoryContent, UUID> {

    private final EntityRepository<HistoryContent, UUID> history;
    private boolean broken;

    public BreakableHistory(EntityRepository<HistoryContent, UUID> history) {
        this.history = history;
    }

    public void setBroken(boolean broken) {
        this.broken = broken;
    }

    @Override
    public boolean create(HistoryContent entity) {
        if (broken) {
            throw new DataSourceException("history is broken");
        }
        return history.create(entity);
    }

    @Override
    public Optional<HistoryContent> findById(UUID id) {
        return history.findById(id);
    }

    @Override
    public List<HistoryContent> findAll() {
        return history.findAll();
    }

    @Override
    public List<HistoryContent> findByField(String field, Object value) {
        return history.findByField(field, value);
    }

    @Override
    public boolean update(HistoryContent entity) {
        return history.update(entity);
    }

    @Override
    public boolean deleteById(UUID id) {
        return history.deleteById(id);
    }

    @Override
    public long count() {
        return history.count();
    }
}