package ru.sfedu.horseclub.utils;

import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;
import java.time.LocalDateTime;
import java.util.UUID;

public final class HistoryFactory {
    private HistoryFactory() {}

    public static HistoryContent create(Object obj, String methodName, HistoryStatus status) {
        HistoryContent h = new HistoryContent();
        h.setId(UUID.randomUUID());
        h.setClassName(obj.getClass().getSimpleName());
        h.setCreatedDate(LocalDateTime.now());
        h.setActor(Constants.DEFAULT_ACTOR);
        h.setMethodName(methodName);
        h.setObject(JsonConverter.objectToMap(obj));
        h.setStatus(status);
        return h;
    }
}