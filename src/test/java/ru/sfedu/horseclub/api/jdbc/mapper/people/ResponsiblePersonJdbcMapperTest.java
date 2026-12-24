package ru.sfedu.horseclub.api.jdbc.mapper.people;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.api.jdbc.JdbcTestSchema;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Person;
import ru.sfedu.horseclub.model.people.ResponsiblePerson;

import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class ResponsiblePersonJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<ResponsiblePerson> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:responsible_person_test", "SA", "");
        JdbcTestSchema.createTables(provider);
        JdbcTestSchema.insertRow(provider, "person", 2L);
        JdbcTestSchema.insertRow(provider, "client", 3L);
        repo = new JdbcCrudRepository<>(provider, new ResponsiblePersonJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        JdbcTestSchema.dropTables(provider);
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        ResponsiblePerson responsible = new ResponsiblePerson();
        responsible.setId(1L);
        responsible.setRelationshipToClient("Parent");
        responsible.setAuthorizedPickup(true);
        responsible.setValidFrom(LocalDate.of(2024, 1, 1));
        responsible.setValidUntil(LocalDate.of(2024, 12, 31));
        Person person = new Person();
        person.setId(2L);
        responsible.setPerson(person);
        Client client = new Client();
        client.setId(3L);
        responsible.setClient(client);

        repo.create(responsible);
        ResponsiblePerson loaded = repo.readById(1L).get();
        assertEquals(responsible.getId(), loaded.getId());
        assertEquals(responsible.getRelationshipToClient(), loaded.getRelationshipToClient());
        assertEquals(responsible.isAuthorizedPickup(), loaded.isAuthorizedPickup());
        assertEquals(responsible.getValidFrom(), loaded.getValidFrom());
        assertEquals(responsible.getValidUntil(), loaded.getValidUntil());
        assertEquals(responsible.getPerson().getId(), loaded.getPerson().getId());
        assertEquals(responsible.getClient().getId(), loaded.getClient().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
