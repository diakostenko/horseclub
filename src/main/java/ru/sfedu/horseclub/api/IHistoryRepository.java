package ru.sfedu.horseclub.api;

import ru.sfedu.horseclub.model.HistoryContent;
import java.util.List;
import java.util.Optional;

public interface IHistoryRepository {
    void save(HistoryContent content);
    Optional<HistoryContent> getById(String id);
    List<HistoryContent> getByClassName(String className);
    List<HistoryContent> getByMethodName(String methodName);
}
