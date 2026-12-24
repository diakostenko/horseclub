package ru.sfedu.horseclub.api;

import ru.sfedu.horseclub.model.history.HistoryContent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IHistoryRepository extends AutoCloseable {
    void save(HistoryContent content);
    Optional<HistoryContent> getById(UUID id);
    List<HistoryContent> getAll();
    List<HistoryContent> getByClassName(String className);
    List<HistoryContent> getByMethodName(String methodName);
    boolean update(HistoryContent content);
    boolean deleteById(UUID id);
    boolean delete(HistoryContent content);

    @Override
    void close();
}
