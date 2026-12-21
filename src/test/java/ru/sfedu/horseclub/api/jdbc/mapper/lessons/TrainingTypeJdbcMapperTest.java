package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.common.RidingLevel;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;
import ru.sfedu.horseclub.model.lessons.TrainingType;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class TrainingTypeJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<TrainingType> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:training_type_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new TrainingTypeJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS training_type");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        TrainingType type = new TrainingType();
        type.setId(1L);
        type.setName("Dressage basics");
        type.setDiscipline(TrainingDiscipline.DRESSAGE);
        type.setLevel(RidingLevel.BEGINNER);
        type.setDescription("Introductory class");
        type.setDefaultMaxParticipants(6);
        type.setRequiredInstructorQualification("Level 2");
        type.setRecommendedEquipment(Arrays.asList("helmet", "boots"));

        repo.create(type);
        TrainingType loaded = repo.readById(1L).get();
        assertEquals(type.getId(), loaded.getId());
        assertEquals(type.getName(), loaded.getName());
        assertEquals(type.getDiscipline(), loaded.getDiscipline());
        assertEquals(type.getLevel(), loaded.getLevel());
        assertEquals(type.getDescription(), loaded.getDescription());
        assertEquals(type.getDefaultMaxParticipants(), loaded.getDefaultMaxParticipants());
        assertEquals(type.getRequiredInstructorQualification(), loaded.getRequiredInstructorQualification());
        assertEquals(type.getRecommendedEquipment(), loaded.getRecommendedEquipment());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
