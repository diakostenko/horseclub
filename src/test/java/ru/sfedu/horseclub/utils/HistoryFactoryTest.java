package ru.sfedu.horseclub.utils;

import org.junit.Test;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.TestBase;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class HistoryFactoryTest extends TestBase {

    @Test
    public void testCreateHistoryContent() {
        HistoryContent content = HistoryFactory.create(
                createTestBean(), "saveHorse", HistoryStatus.SUCCESS);

        assertNotNull(content.getId());
        assertTrue(content.getId().length() > 0);
        assertEquals("TestBean", content.getClassName());
        assertNotNull(content.getCreatedAt());
        assertEquals(Constants.DEFAULT_ACTOR, content.getActor());
        assertEquals("saveHorse", content.getMethodName());
        assertEquals(JsonConverter.objectToMap(createTestBean()), content.getObject());
        assertEquals(HistoryStatus.SUCCESS, content.getStatus());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateHistoryContentWithNullObject() {
        HistoryFactory.create(null, "saveHorse", HistoryStatus.SUCCESS);
    }
}
