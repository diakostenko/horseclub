package ru.sfedu.horseclub.api.jdbc.mapper.services;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.services.PriceCategory;
import ru.sfedu.horseclub.model.services.PriceItem;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class PriceItemJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<PriceItem> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:price_item_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new PriceItemJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS price_item");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        PriceItem item = new PriceItem();
        item.setId(1L);
        item.setName("Private lesson");
        item.setCategory(PriceCategory.TRAINING_SESSION);
        item.setUnitPrice(new BigDecimal("85.00"));
        item.setCurrencyCode("USD");
        item.setUnitOfMeasure("hour");
        item.setValidFrom(LocalDate.of(2024, 1, 1));
        item.setValidUntil(LocalDate.of(2024, 12, 31));

        repo.create(item);
        PriceItem loaded = repo.readById(1L).get();
        assertEquals(item.getId(), loaded.getId());
        assertEquals(item.getName(), loaded.getName());
        assertEquals(item.getCategory(), loaded.getCategory());
        assertEquals(0, item.getUnitPrice().compareTo(loaded.getUnitPrice()));
        assertEquals(item.getCurrencyCode(), loaded.getCurrencyCode());
        assertEquals(item.getUnitOfMeasure(), loaded.getUnitOfMeasure());
        assertEquals(item.getValidFrom(), loaded.getValidFrom());
        assertEquals(item.getValidUntil(), loaded.getValidUntil());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
