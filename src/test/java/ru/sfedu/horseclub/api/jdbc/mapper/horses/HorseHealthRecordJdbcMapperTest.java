package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.horses.HealthEventType;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseHealthRecord;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class HorseHealthRecordJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<HorseHealthRecord> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:horse_health_record_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new HorseHealthRecordJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS horse_health_record");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        HorseHealthRecord record = new HorseHealthRecord();
        record.setId(1L);
        record.setRecordedOn(LocalDate.of(2024, 1, 10));
        record.setEventType(HealthEventType.VACCINATION);
        record.setDescription("Annual vaccination");
        record.setPractitionerName("Dr. Smith");
        record.setFollowUpDate(LocalDate.of(2024, 2, 10));
        record.setOutcome("Healthy");
        Horse horse = new Horse();
        horse.setId(12L);
        record.setHorse(horse);

        repo.create(record);
        HorseHealthRecord loaded = repo.readById(1L).get();
        assertEquals(record.getId(), loaded.getId());
        assertEquals(record.getRecordedOn(), loaded.getRecordedOn());
        assertEquals(record.getEventType(), loaded.getEventType());
        assertEquals(record.getDescription(), loaded.getDescription());
        assertEquals(record.getPractitionerName(), loaded.getPractitionerName());
        assertEquals(record.getFollowUpDate(), loaded.getFollowUpDate());
        assertEquals(record.getOutcome(), loaded.getOutcome());
        assertEquals(record.getHorse().getId(), loaded.getHorse().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
