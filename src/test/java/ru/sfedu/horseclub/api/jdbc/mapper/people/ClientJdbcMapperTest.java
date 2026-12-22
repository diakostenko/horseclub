package ru.sfedu.horseclub.api.jdbc.mapper.people;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.common.RidingLevel;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.ClientStatus;
import ru.sfedu.horseclub.model.people.Person;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class ClientJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Client> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:client_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new ClientJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS client");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Client client = new Client();
        client.setId(1L);
        client.setMemberSince(LocalDate.of(2022, 6, 1));
        client.setStatus(ClientStatus.ACTIVE);
        client.setExperienceLevel(RidingLevel.INTERMEDIATE);
        client.setPreferredDiscipline(TrainingDiscipline.DRESSAGE);
        client.setRidingGoals("Improve balance");
        Person person = new Person();
        person.setId(2L);
        client.setPerson(person);

        repo.create(client);
        Client loaded = repo.readById(1L).get();
        assertEquals(client.getId(), loaded.getId());
        assertEquals(client.getMemberSince(), loaded.getMemberSince());
        assertEquals(client.getStatus(), loaded.getStatus());
        assertEquals(client.getExperienceLevel(), loaded.getExperienceLevel());
        assertEquals(client.getPreferredDiscipline(), loaded.getPreferredDiscipline());
        assertEquals(client.getRidingGoals(), loaded.getRidingGoals());
        assertEquals(client.getPerson().getId(), loaded.getPerson().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
