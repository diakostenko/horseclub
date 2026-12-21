package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class HorseFeedingPlanJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<HorseFeedingPlan> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:feeding_plan_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new HorseFeedingPlanJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS horse_feeding_plan");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        HorseFeedingPlan plan = new HorseFeedingPlan();
        plan.setId(1L);
        plan.setValidFrom(LocalDate.of(2024, 1, 1));
        plan.setValidUntil(LocalDate.of(2024, 12, 31));
        plan.setFeedingTimes(Arrays.asList(LocalTime.of(8, 0), LocalTime.of(17, 30)));
        Map<String, Double> ingredients = new LinkedHashMap<>();
        ingredients.put("oats", 1250.5);
        ingredients.put("hay", 3000.0);
        plan.setIngredientAmountsGrams(ingredients);
        plan.setNotes("Winter plan");

        repo.create(plan);
        HorseFeedingPlan loaded = repo.readById(1L).get();
        assertEquals(plan.getId(), loaded.getId());
        assertEquals(plan.getValidFrom(), loaded.getValidFrom());
        assertEquals(plan.getValidUntil(), loaded.getValidUntil());
        assertEquals(plan.getFeedingTimes(), loaded.getFeedingTimes());
        assertEquals(plan.getIngredientAmountsGrams(), loaded.getIngredientAmountsGrams());
        assertEquals(plan.getNotes(), loaded.getNotes());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
