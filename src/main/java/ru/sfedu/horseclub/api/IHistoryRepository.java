package ru.sfedu.horseclub.api;

import ru.sfedu.horseclub.model.history.HistoryContent;
import java.util.List;
import java.util.Optional;

public interface IHistoryRepository extends AutoCloseable {
    void save(HistoryContent content);
    Optional<HistoryContent> getById(String id);
    List<HistoryContent> getAll();
    List<HistoryContent> getByClassName(String className);
    List<HistoryContent> getByMethodName(String methodName);
    boolean update(HistoryContent content);
    boolean deleteById(String id);
    boolean delete(HistoryContent content);
}
