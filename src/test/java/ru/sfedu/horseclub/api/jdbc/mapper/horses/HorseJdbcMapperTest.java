package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseSex;
import ru.sfedu.horseclub.model.horses.HorseTrainingLevel;
import ru.sfedu.horseclub.model.horses.HorseWorkStatus;
import ru.sfedu.horseclub.model.horses.Stall;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class HorseJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Horse> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:horse_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new HorseJdbcMapper());
    }
    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS horse");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Horse h = new Horse();
        h.setId(1L);
        h.setRegisteredName("Storm");
        h.setBreed("Arabian");
        h.setBirthDate(LocalDate.of(2018, 5, 1));
        h.setSex(HorseSex.GELDING);
        h.setCoatColor("Bay");
        h.setHeightAtWithersCm(155.5);
        h.setRegistrationNumber("REG-001");
        h.setTrainingLevel(HorseTrainingLevel.INTERMEDIATE);
        h.setWorkStatus(HorseWorkStatus.IN_SERVICE);
        Stall stall = new Stall();
        stall.setId(7L);
        h.setCurrentStall(stall);

        repo.create(h);
        Horse loaded = repo.readById(1L).get();
        assertEquals(h.getId(), loaded.getId());
        assertEquals("Storm", loaded.getRegisteredName());
        assertEquals(LocalDate.of(2018, 5, 1), loaded.getBirthDate());
        assertEquals("Arabian", loaded.getBreed());
        assertEquals(HorseSex.GELDING, loaded.getSex());
        assertEquals("Bay", loaded.getCoatColor());
        assertEquals(Double.valueOf(155.5), loaded.getHeightAtWithersCm());
        assertEquals("REG-001", loaded.getRegistrationNumber());
        assertEquals(HorseTrainingLevel.INTERMEDIATE, loaded.getTrainingLevel());
        assertEquals(HorseWorkStatus.IN_SERVICE, loaded.getWorkStatus());
        assertEquals(Long.valueOf(7L), loaded.getCurrentStall().getId());
    }

    @Test(expected = RepositoryException.class)
    public void testCreateWithoutRegisteredName() {
        Horse horse = new Horse();
        horse.setId(1L);
        repo.create(horse);
    }
}