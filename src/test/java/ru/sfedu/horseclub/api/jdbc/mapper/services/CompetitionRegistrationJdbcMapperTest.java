package ru.sfedu.horseclub.api.jdbc.mapper.services;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.api.jdbc.JdbcTestSchema;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Competition;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.services.RegistrationStatus;

import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

public class CompetitionRegistrationJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<CompetitionRegistration> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(
                DbPlatform.HSQLDB, "jdbc:hsqldb:mem:competition_registration_test", "SA", "");
        JdbcTestSchema.createTables(provider);
        JdbcTestSchema.insertRow(provider, "competition", 2L);
        JdbcTestSchema.insertRow(provider, "client", 3L);
        JdbcTestSchema.insertHorse(provider, 4L);
        repo = new JdbcCrudRepository<>(provider, new CompetitionRegistrationJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        JdbcTestSchema.dropTables(provider);
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        CompetitionRegistration registration = new CompetitionRegistration();
        registration.setId(1L);
        registration.setRegisteredAt(LocalDateTime.of(2024, 4, 1, 12, 0));
        registration.setCategory("Junior");
        registration.setStatus(RegistrationStatus.REGISTERED);
        registration.setResultPlacement(2);
        registration.setScore(87.5);
        Competition competition = new Competition();
        competition.setId(2L);
        registration.setCompetition(competition);
        Client client = new Client();
        client.setId(3L);
        registration.setClient(client);
        Horse horse = new Horse();
        horse.setId(4L);
        registration.setHorse(horse);

        repo.create(registration);
        CompetitionRegistration loaded = repo.readById(1L).get();
        assertEquals(registration.getId(), loaded.getId());
        assertEquals(registration.getRegisteredAt(), loaded.getRegisteredAt());
        assertEquals(registration.getCategory(), loaded.getCategory());
        assertEquals(registration.getStatus(), loaded.getStatus());
        assertEquals(registration.getResultPlacement(), loaded.getResultPlacement());
        assertEquals(registration.getScore(), loaded.getScore());
        assertEquals(registration.getCompetition().getId(), loaded.getCompetition().getId());
        assertEquals(registration.getClient().getId(), loaded.getClient().getId());
        assertEquals(registration.getHorse().getId(), loaded.getHorse().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
