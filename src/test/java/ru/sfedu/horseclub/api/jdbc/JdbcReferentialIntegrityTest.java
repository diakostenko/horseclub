package ru.sfedu.horseclub.api.jdbc;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

@RunWith(Parameterized.class)
public class JdbcReferentialIntegrityTest {
    private static final String URL = "jdbc:hsqldb:mem:referential_integrity_test";
    private static final long PARENT_ID = 100L;
    private static final long CHILD_ID = 200L;

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> relationships() {
        return Arrays.asList(new Object[][]{
                {new Relationship("horse", "current_stall_id", "stall")},
                {new Relationship("horse_health_record", "horse_id", "horse")},
                {new Relationship("rental", "client_id", "client")},
                {new Relationship("rental", "horse_id", "horse")},
                {new Relationship("rental", "equipment_id", "equipment")},
                {new Relationship("payment", "booking_id", "booking")},
                {new Relationship("payment", "subscription_id", "subscription")},
                {new Relationship("payment", "rental_id", "rental")},
                {new Relationship("payment", "competition_registration_id", "competition_registration")},
                {new Relationship("competition_registration", "competition_id", "competition")},
                {new Relationship("competition_registration", "client_id", "client")},
                {new Relationship("competition_registration", "horse_id", "horse")},
                {new Relationship("responsible_person", "person_id", "person")},
                {new Relationship("responsible_person", "client_id", "client")},
                {new Relationship("insurance_policy", "insured_instructor_id", "instructor")},
                {new Relationship("instructor", "person_id", "person")},
                {new Relationship("client", "person_id", "person")},
                {new Relationship("employee_meal", "employee_id", "employee")},
                {new Relationship("employee", "person_id", "person")},
                {new Relationship("arena_schedule", "arena_id", "arena")},
                {new Relationship("booking", "client_id", "client")},
                {new Relationship("booking", "training_id", "training_session")},
                {new Relationship("booking", "subscription_id", "subscription")},
                {new Relationship("training_session", "instructor_id", "instructor")},
                {new Relationship("training_session", "arena_id", "arena")},
                {new Relationship("training_session", "training_type_id", "training_type")},
                {new Relationship("subscription", "client_id", "client")}
        });
    }

    private final Relationship relationship;
    private DbConnectionProvider provider;

    public JdbcReferentialIntegrityTest(Relationship relationship) {
        this.relationship = relationship;
    }

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, URL, "SA", "");
        JdbcTestSchema.createTables(provider);
    }

    @After
    public void tearDown() {
        JdbcTestSchema.dropTables(provider);
    }

    @Test
    public void testAcceptsReferenceToExistingRecord() throws SQLException {
        insertParent(relationship.referencedTable, PARENT_ID);

        assertEquals(1, insertChild(PARENT_ID));
    }

    @Test
    public void testRejectsReferenceToMissingRecord() {
        SQLException exception = assertThrows(SQLException.class, () -> insertChild(PARENT_ID));

        assertNotNull(exception.getSQLState());
        assertTrue(exception.getSQLState().startsWith("23"));
    }

    private void insertParent(String table, long id) {
        if ("horse".equals(table)) {
            JdbcTestSchema.insertHorse(provider, id);
        } else {
            JdbcTestSchema.insertRow(provider, table, id);
        }
    }

    private int insertChild(long referencedId) throws SQLException {
        String sql;
        if ("horse".equals(relationship.table)) {
            sql = "INSERT INTO horse (id, registered_name, " + relationship.foreignKey + ") VALUES (?, ?, ?)";
        } else {
            sql = "INSERT INTO " + relationship.table + " (id, " + relationship.foreignKey + ") VALUES (?, ?)";
        }

        try (Connection connection = provider.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, CHILD_ID);
            if ("horse".equals(relationship.table)) {
                statement.setString(2, "Test horse");
                statement.setLong(3, referencedId);
            } else {
                statement.setLong(2, referencedId);
            }
            return statement.executeUpdate();
        }
    }

    public static class Relationship {
        private final String table;
        private final String foreignKey;
        private final String referencedTable;

        public Relationship(String table, String foreignKey, String referencedTable) {
            this.table = table;
            this.foreignKey = foreignKey;
            this.referencedTable = referencedTable;
        }

        @Override
        public String toString() {
            return table + "." + foreignKey + " -> " + referencedTable;
        }
    }
}
