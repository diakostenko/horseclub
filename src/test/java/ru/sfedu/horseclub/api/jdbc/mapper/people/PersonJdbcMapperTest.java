package ru.sfedu.horseclub.api.jdbc.mapper.people;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.people.Person;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class PersonJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Person> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:person_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new PersonJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS person");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Person person = new Person();
        person.setId(1L);
        person.setFirstName("Alex");
        person.setLastName("Rider");
        person.setBirthDate(LocalDate.of(1990, 4, 5));
        person.setPhone("+10000000000");
        person.setEmail("alex@example.com");
        person.setMailingAddress("1 Main Street");

        repo.create(person);
        Person loaded = repo.readById(1L).get();
        assertEquals(person.getId(), loaded.getId());
        assertEquals(person.getFirstName(), loaded.getFirstName());
        assertEquals(person.getLastName(), loaded.getLastName());
        assertEquals(person.getBirthDate(), loaded.getBirthDate());
        assertEquals(person.getPhone(), loaded.getPhone());
        assertEquals(person.getEmail(), loaded.getEmail());
        assertEquals(person.getMailingAddress(), loaded.getMailingAddress());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
