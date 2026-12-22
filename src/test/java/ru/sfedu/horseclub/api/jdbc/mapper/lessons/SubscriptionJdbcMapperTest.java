package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.lessons.SubscriptionStatus;
import ru.sfedu.horseclub.model.people.Client;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class SubscriptionJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Subscription> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:subscription_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new SubscriptionJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS subscription");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Subscription subscription = new Subscription();
        subscription.setId(1L);
        subscription.setPurchasedOn(LocalDate.of(2024, 1, 1));
        subscription.setValidFrom(LocalDate.of(2024, 1, 1));
        subscription.setValidUntil(LocalDate.of(2024, 6, 30));
        subscription.setIncludedSessions(12);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setTerms("Valid for six months");
        Client client = new Client();
        client.setId(2L);
        subscription.setClient(client);

        repo.create(subscription);
        Subscription loaded = repo.readById(1L).get();
        assertEquals(subscription.getId(), loaded.getId());
        assertEquals(subscription.getPurchasedOn(), loaded.getPurchasedOn());
        assertEquals(subscription.getValidFrom(), loaded.getValidFrom());
        assertEquals(subscription.getValidUntil(), loaded.getValidUntil());
        assertEquals(subscription.getIncludedSessions(), loaded.getIncludedSessions());
        assertEquals(subscription.getStatus(), loaded.getStatus());
        assertEquals(subscription.getTerms(), loaded.getTerms());
        assertEquals(subscription.getClient().getId(), loaded.getClient().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
