package ru.sfedu.horseclub.api.jdbc;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.mapper.people.ClientJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.PersonJdbcMapper;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Person;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Ошибки update и delete: репозиторий бросает RepositoryException.
 */
public class JdbcRepositoryErrorTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Person> people;
    private JdbcCrudRepository<Client> clients;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:repository_error_test", "SA", "");
        people = new JdbcCrudRepository<>(provider, new PersonJdbcMapper());
        clients = new JdbcCrudRepository<>(provider, new ClientJdbcMapper());
        people.create(person(1L));
        clients.create(client(1L));
    }

    @After
    public void tearDown() {
        clients.close();
        people.close();
        JdbcTestSchema.dropTables(provider);
    }

    @Test
    public void testUpdateWithMissingReferenceFails() {
        assertThrows(RepositoryException.class, () -> clients.update(client(99L)));
    }

    @Test
    public void testDeleteReferencedRecordFails() {
        assertThrows(RepositoryException.class, () -> people.deleteById(1L));
        assertTrue(people.readById(1L).isPresent());
    }

    private Person person(long id) {
        Person person = new Person();
        person.setId(id);
        return person;
    }

    private Client client(long personId) {
        Client client = new Client();
        client.setId(1L);
        client.setPerson(person(personId));
        return client;
    }
}
