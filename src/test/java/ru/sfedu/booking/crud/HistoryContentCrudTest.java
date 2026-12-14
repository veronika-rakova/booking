package ru.sfedu.booking.crud;

import java.util.Map;
import java.util.UUID;

import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class HistoryContentCrudTest extends CrudTestBase<HistoryContent, UUID> {

    @Override
    protected CrudService<HistoryContent, UUID> crud() {
        return api.history();
    }

    @Override
    protected EntitySettings<HistoryContent, UUID> settings() {
        return EntityCatalog.HISTORY;
    }

    @Override
    protected HistoryContent newEntity() {
        return new HistoryContent("Room", "addRoom", Map.of("name", "Blue"), HistoryStatus.SUCCESS);
    }

    @Override
    protected void change(HistoryContent entity) {
        entity.setActor("admin");
    }

    @Override
    protected void spoil(HistoryContent entity) {
        entity.setMethodName(null);
    }
}