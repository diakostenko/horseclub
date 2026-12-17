package ru.sfedu.horseclub.utils;

import org.junit.Test;
import ru.sfedu.horseclub.TestBase;
import ru.sfedu.horseclub.TestBean;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class JsonConverterTest extends TestBase {

    @Test
    public void testObjectToJsonMap() {
        Map<String, Object> map = JsonConverter.objectToMap(createTestBean());
        assertEquals("horse", map.get("name"));
        assertEquals(67, map.get("value"));
    }

    @Test(expected= NullPointerException.class)
    public void testObjectToJsonMapWithNull() {
        JsonConverter.objectToMap(null);
    }

    @Test
    public void testJsonToObjectList() {
        Map<String, Object> map = JsonConverter.objectToMap(createTestBean());
        List<TestBean> beans = JsonConverter.jsonArrayToObjectList(List.of(map), TestBean.class);
        assertEquals(1, beans.size());
        assertEquals("horse", beans.get(0).getName());
        assertEquals(67, beans.get(0).getValue());
    }

    @Test
    public void testJsonArrayToObjectListEmpty() {
        List<TestBean> beans = JsonConverter.jsonArrayToObjectList(List.of(), TestBean.class);
        assertTrue(beans.isEmpty());
    }

    @Test(expected = ClassCastException.class)
    public void testJsonArrayToObjectListWrongFields() {
        JsonConverter.jsonArrayToObjectList(List.of(Map.of("unknown", 1)), TestBean.class);
    }
}
