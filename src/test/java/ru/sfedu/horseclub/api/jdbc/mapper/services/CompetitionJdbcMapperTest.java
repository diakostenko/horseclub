package ru.sfedu.horseclub.api.jdbc.mapper.services;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;
import ru.sfedu.horseclub.model.services.Competition;
import ru.sfedu.horseclub.model.services.CompetitionStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

public class CompetitionJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Competition> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:competition_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new CompetitionJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS competition");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Competition competition = new Competition();
        competition.setId(1L);
        competition.setName("Spring Cup");
        competition.setDiscipline(TrainingDiscipline.SHOW_JUMPING);
        competition.setVenue("Main arena");
        competition.setStartAt(LocalDateTime.of(2024, 5, 1, 10, 0));
        competition.setRegistrationDeadline(LocalDate.of(2024, 4, 20));
        competition.setStatus(CompetitionStatus.REGISTRATION_OPEN);

        repo.create(competition);
        Competition loaded = repo.readById(1L).get();
        assertEquals(competition.getId(), loaded.getId());
        assertEquals(competition.getName(), loaded.getName());
        assertEquals(competition.getDiscipline(), loaded.getDiscipline());
        assertEquals(competition.getVenue(), loaded.getVenue());
        assertEquals(competition.getStartAt(), loaded.getStartAt());
        assertEquals(competition.getRegistrationDeadline(), loaded.getRegistrationDeadline());
        assertEquals(competition.getStatus(), loaded.getStatus());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
