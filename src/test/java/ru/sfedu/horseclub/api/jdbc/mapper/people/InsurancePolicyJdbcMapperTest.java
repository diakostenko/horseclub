package ru.sfedu.horseclub.api.jdbc.mapper.people;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.people.InsurancePolicy;
import ru.sfedu.horseclub.model.people.InsuranceType;
import ru.sfedu.horseclub.model.people.Instructor;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class InsurancePolicyJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<InsurancePolicy> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:insurance_policy_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new InsurancePolicyJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS insurance_policy");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        InsurancePolicy policy = new InsurancePolicy();
        policy.setId(1L);
        policy.setPolicyNumber("POL-100");
        policy.setProviderName("Equine Insurance");
        policy.setPolicyType(InsuranceType.LIABILITY);
        policy.setCoverageStart(LocalDate.of(2024, 1, 1));
        policy.setCoverageEnd(LocalDate.of(2024, 12, 31));
        policy.setCoverageLimit(new BigDecimal("25000.00"));
        Instructor instructor = new Instructor();
        instructor.setId(2L);
        policy.setInsuredInstructor(instructor);

        repo.create(policy);
        InsurancePolicy loaded = repo.readById(1L).get();
        assertEquals(policy.getId(), loaded.getId());
        assertEquals(policy.getPolicyNumber(), loaded.getPolicyNumber());
        assertEquals(policy.getProviderName(), loaded.getProviderName());
        assertEquals(policy.getPolicyType(), loaded.getPolicyType());
        assertEquals(policy.getCoverageStart(), loaded.getCoverageStart());
        assertEquals(policy.getCoverageEnd(), loaded.getCoverageEnd());
        assertEquals(0, policy.getCoverageLimit().compareTo(loaded.getCoverageLimit()));
        assertEquals(policy.getInsuredInstructor().getId(), loaded.getInsuredInstructor().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
