package ru.sfedu.horseclub.api.jdbc.mapper.people;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.people.Instructor;
import ru.sfedu.horseclub.model.people.Person;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class InstructorJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Instructor> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:instructor_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new InstructorJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS instructor");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Instructor instructor = new Instructor();
        instructor.setId(1L);
        instructor.setQualification("Senior instructor");
        instructor.setSpecialties(Arrays.asList("Dressage", "Jumping"));
        instructor.setCertificateNumber("CERT-123");
        instructor.setActiveSince(LocalDate.of(2018, 9, 1));
        instructor.setMaximumGroupSize(8);
        Person person = new Person();
        person.setId(2L);
        instructor.setPerson(person);

        repo.create(instructor);
        Instructor loaded = repo.readById(1L).get();
        assertEquals(instructor.getId(), loaded.getId());
        assertEquals(instructor.getQualification(), loaded.getQualification());
        assertEquals(instructor.getSpecialties(), loaded.getSpecialties());
        assertEquals(instructor.getCertificateNumber(), loaded.getCertificateNumber());
        assertEquals(instructor.getActiveSince(), loaded.getActiveSince());
        assertEquals(instructor.getMaximumGroupSize(), loaded.getMaximumGroupSize());
        assertEquals(instructor.getPerson().getId(), loaded.getPerson().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
