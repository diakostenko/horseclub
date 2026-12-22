package ru.sfedu.horseclub.api.jdbc;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import ru.sfedu.horseclub.api.jdbc.mapper.horses.*;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.*;
import ru.sfedu.horseclub.api.jdbc.mapper.people.*;
import ru.sfedu.horseclub.api.jdbc.mapper.services.*;
import ru.sfedu.horseclub.api.jdbc.mapper.tack.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;

@RunWith(Parameterized.class)
public class JdbcMapperNegativeTest {
    private final IJdbcEntityMapper<?> mapper;
    private Connection connection;

    public JdbcMapperNegativeTest(IJdbcEntityMapper<?> mapper) {
        this.mapper = mapper;
    }

    @Parameterized.Parameters
    public static Collection<Object[]> mappers() {
        return Arrays.asList(new Object[][]{
                {new HorseFeedingPlanJdbcMapper()},
                {new HorseHealthRecordJdbcMapper()},
                {new HorseJdbcMapper()},
                {new StallJdbcMapper()},
                {new ArenaJdbcMapper()},
                {new ArenaScheduleJdbcMapper()},
                {new BookingJdbcMapper()},
                {new SubscriptionJdbcMapper()},
                {new TrainingSessionJdbcMapper()},
                {new TrainingTypeJdbcMapper()},
                {new ClientJdbcMapper()},
                {new EmployeeJdbcMapper()},
                {new EmployeeMealJdbcMapper()},
                {new InstructorJdbcMapper()},
                {new InsurancePolicyJdbcMapper()},
                {new PersonJdbcMapper()},
                {new ResponsiblePersonJdbcMapper()},
                {new CompetitionJdbcMapper()},
                {new CompetitionRegistrationJdbcMapper()},
                {new PaymentJdbcMapper()},
                {new PriceItemJdbcMapper()},
                {new RentalJdbcMapper()},
                {new EquipmentJdbcMapper()}
        });
    }

    @Before
    public void setUp() {
        connection = new DbConnectionProvider(
                DbPlatform.HSQLDB, "jdbc:hsqldb:mem:mapper_negative_test", "SA", "").getConnection();
    }

    @After
    public void tearDown() throws SQLException {
        connection.close();
    }

    @Test(expected = SQLException.class)
    public void testMapWithoutEntityColumns() throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("VALUES (1)");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            mapper.map(rs);
        }
    }

    @Test(expected = NullPointerException.class)
    public void testBindNullEntity() throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("VALUES (1)")) {
            mapper.bind(ps, null);
        }
    }
}