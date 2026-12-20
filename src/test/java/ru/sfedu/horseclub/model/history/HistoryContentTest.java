package ru.sfedu.horseclub.model.history;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class HistoryContentTest {

    @Test
    public void testAccessorsWithValues() {
        HistoryContent content = new HistoryContent();
        UUID id = UUID.fromString("0c467784-53b2-48aa-b0e6-62fd7fd4e23e");
        LocalDateTime createdDate = LocalDateTime.parse("2025-01-02T03:04:05");
        Map<String, Object> object = Map.of("name", "horse");

        content.setId(id);
        content.setClassName("Horse");
        content.setCreatedDate(createdDate);
        content.setActor("stable-manager");
        content.setMethodName("updateHorse");
        content.setObject(object);
        content.setStatus(HistoryStatus.SUCCESS);

        assertEquals(id, content.getId());
        assertEquals("Horse", content.getClassName());
        assertEquals(createdDate, content.getCreatedDate());
        assertEquals("stable-manager", content.getActor());
        assertEquals("updateHorse", content.getMethodName());
        assertEquals(object, content.getObject());
        assertEquals(HistoryStatus.SUCCESS, content.getStatus());
    }

    @Test
    public void testAccessorsWithEmptyValues() {
        HistoryContent content = new HistoryContent();

        assertNull(content.getId());
        assertNull(content.getClassName());
        assertNull(content.getCreatedDate());
        assertNull(content.getActor());
        assertNull(content.getMethodName());
        assertNull(content.getObject());
        assertNull(content.getStatus());

        content.setId(null);
        content.setClassName(null);
        content.setCreatedDate(null);
        content.setActor(null);
        content.setMethodName(null);
        content.setObject(null);
        content.setStatus(null);

        assertNull(content.getId());
        assertNull(content.getClassName());
        assertNull(content.getCreatedDate());
        assertNull(content.getActor());
        assertNull(content.getMethodName());
        assertNull(content.getObject());
        assertNull(content.getStatus());
    }
}
