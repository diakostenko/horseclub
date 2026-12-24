package ru.sfedu.horseclub.cli;

import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;

public interface CliRepositoryFactory {
    <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> entityType);

    IHistoryRepository createHistoryRepository();
}
