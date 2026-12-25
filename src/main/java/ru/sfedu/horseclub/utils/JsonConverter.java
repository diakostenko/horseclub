package ru.sfedu.horseclub.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class JsonConverter {
    private static final Logger log = LogManager.getLogger(JsonConverter.class);
    private static final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private JsonConverter() {}

//    в список объектов
    public static <T> List<T> jsonArrayToObjectList(List<Map<String, Object>> maps, Class<T> tClass) {
        try {
            CollectionType listType = mapper.getTypeFactory().constructCollectionType(List.class, tClass);
            return mapper.convertValue(maps, listType);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw new ClassCastException(e.getMessage());
        }
    }
//    в объект
    public static Map<String, Object> objectToMap(Object object) {
        Objects.requireNonNull(object, "object must not be null");
        log.debug("objectToMap[0]: {}", object);
        return mapper.convertValue(object, new TypeReference<Map<String, Object>>() {});
    }
}
