package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.api.jdbc.JdbcTestSchema;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.people.Client;

import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

public class BookingJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Booking> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:booking_test", "SA", "");
        JdbcTestSchema.createTables(provider);
        JdbcTestSchema.insertRow(provider, "client", 2L);
        JdbcTestSchema.insertRow(provider, "training_session", 3L);
        JdbcTestSchema.insertRow(provider, "subscription", 4L);
        repo = new JdbcCrudRepository<>(provider, new BookingJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        JdbcTestSchema.dropTables(provider);
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setCreatedAt(LocalDateTime.of(2024, 2, 1, 9, 30));
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCancelledAt(LocalDateTime.of(2024, 2, 2, 9, 30));
        booking.setCancellationReason("Schedule change");
        Client client = new Client();
        client.setId(2L);
        booking.setClient(client);
        TrainingSession training = new TrainingSession();
        training.setId(3L);
        booking.setTraining(training);
        Subscription subscription = new Subscription();
        subscription.setId(4L);
        booking.setSubscription(subscription);

        repo.create(booking);
        Booking loaded = repo.readById(1L).get();
        assertEquals(booking.getId(), loaded.getId());
        assertEquals(booking.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(booking.getStatus(), loaded.getStatus());
        assertEquals(booking.getCancelledAt(), loaded.getCancelledAt());
        assertEquals(booking.getCancellationReason(), loaded.getCancellationReason());
        assertEquals(booking.getClient().getId(), loaded.getClient().getId());
        assertEquals(booking.getTraining().getId(), loaded.getTraining().getId());
        assertEquals(booking.getSubscription().getId(), loaded.getSubscription().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
