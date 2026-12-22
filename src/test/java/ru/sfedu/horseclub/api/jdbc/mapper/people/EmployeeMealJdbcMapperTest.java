package ru.sfedu.horseclub.api.jdbc.mapper.people;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.people.Employee;
import ru.sfedu.horseclub.model.people.EmployeeMeal;
import ru.sfedu.horseclub.model.people.MealType;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.Assert.assertEquals;

public class EmployeeMealJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<EmployeeMeal> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:employee_meal_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new EmployeeMealJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS employee_meal");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        EmployeeMeal meal = new EmployeeMeal();
        meal.setId(1L);
        meal.setMealDate(LocalDate.of(2024, 7, 1));
        meal.setMealTime(LocalTime.of(12, 30));
        meal.setMealType(MealType.LUNCH);
        meal.setMenuDescription("Vegetable soup");
        meal.setDietaryNotes("No nuts");
        Employee employee = new Employee();
        employee.setId(2L);
        meal.setEmployee(employee);

        repo.create(meal);
        EmployeeMeal loaded = repo.readById(1L).get();
        assertEquals(meal.getId(), loaded.getId());
        assertEquals(meal.getMealDate(), loaded.getMealDate());
        assertEquals(meal.getMealTime(), loaded.getMealTime());
        assertEquals(meal.getMealType(), loaded.getMealType());
        assertEquals(meal.getMenuDescription(), loaded.getMenuDescription());
        assertEquals(meal.getDietaryNotes(), loaded.getDietaryNotes());
        assertEquals(meal.getEmployee().getId(), loaded.getEmployee().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
