package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.horses.FlooringType;
import ru.sfedu.horseclub.model.horses.Stall;
import ru.sfedu.horseclub.model.horses.VentilationType;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.Assert.assertEquals;

public class StallJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Stall> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:stall_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new StallJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS stall");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Stall stall = new Stall();
        stall.setId(1L);
        stall.setStallNumber("A-01");
        stall.setStableLocation("North stable");
        stall.setAreaSquareMeters(14.5);
        stall.setVentilationType(VentilationType.NATURAL);
        stall.setFlooringType(FlooringType.RUBBER);
        stall.setHasWaterTrough(true);

        repo.create(stall);
        Stall loaded = repo.readById(1L).get();
        assertEquals(stall.getId(), loaded.getId());
        assertEquals(stall.getStallNumber(), loaded.getStallNumber());
        assertEquals(stall.getStableLocation(), loaded.getStableLocation());
        assertEquals(stall.getAreaSquareMeters(), loaded.getAreaSquareMeters());
        assertEquals(stall.getVentilationType(), loaded.getVentilationType());
        assertEquals(stall.getFlooringType(), loaded.getFlooringType());
        assertEquals(stall.isHasWaterTrough(), loaded.isHasWaterTrough());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
