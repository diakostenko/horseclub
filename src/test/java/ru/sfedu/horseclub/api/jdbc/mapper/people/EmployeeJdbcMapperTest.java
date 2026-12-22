package ru.sfedu.horseclub.api.jdbc.mapper.people;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.people.ContractType;
import ru.sfedu.horseclub.model.people.Employee;
import ru.sfedu.horseclub.model.people.EmploymentStatus;
import ru.sfedu.horseclub.model.people.Person;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class EmployeeJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Employee> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:employee_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new EmployeeJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS employee");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setJobTitle("Stable manager");
        employee.setHiredOn(LocalDate.of(2020, 3, 10));
        employee.setEmploymentStatus(EmploymentStatus.ACTIVE);
        employee.setContractType(ContractType.FULL_TIME);
        Person person = new Person();
        person.setId(2L);
        employee.setPerson(person);

        repo.create(employee);
        Employee loaded = repo.readById(1L).get();
        assertEquals(employee.getId(), loaded.getId());
        assertEquals(employee.getJobTitle(), loaded.getJobTitle());
        assertEquals(employee.getHiredOn(), loaded.getHiredOn());
        assertEquals(employee.getEmploymentStatus(), loaded.getEmploymentStatus());
        assertEquals(employee.getContractType(), loaded.getContractType());
        assertEquals(employee.getPerson().getId(), loaded.getPerson().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
