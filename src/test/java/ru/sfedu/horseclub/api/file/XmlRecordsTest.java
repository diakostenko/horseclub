package ru.sfedu.horseclub.api.file;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class XmlRecordsTest {
    @Test
    public void testGetRecord() {
        assertEquals(List.of("a"), new XmlCrudRepository.XmlRecords<>(List.of("a")).getRecord());
    }

    @Test
    public void testGetRecordFromNull() {
        assertTrue(new XmlCrudRepository.XmlRecords<String>(null).getRecord().isEmpty());
    }
}