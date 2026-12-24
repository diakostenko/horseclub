package ru.sfedu.horseclub.api.jdbc.mapper.services;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.api.jdbc.JdbcTestSchema;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.services.Payment;
import ru.sfedu.horseclub.model.services.PaymentMethod;
import ru.sfedu.horseclub.model.services.PaymentStatus;
import ru.sfedu.horseclub.model.services.Rental;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

public class PaymentJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Payment> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:payment_test", "SA", "");
        JdbcTestSchema.createTables(provider);
        JdbcTestSchema.insertRow(provider, "booking", 2L);
        JdbcTestSchema.insertRow(provider, "subscription", 3L);
        JdbcTestSchema.insertRow(provider, "rental", 4L);
        JdbcTestSchema.insertRow(provider, "competition_registration", 5L);
        repo = new JdbcCrudRepository<>(provider, new PaymentJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        JdbcTestSchema.dropTables(provider);
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Payment payment = new Payment();
        payment.setId(1L);
        payment.setAmount(new BigDecimal("125.50"));
        payment.setCurrencyCode("USD");
        payment.setStatus(PaymentStatus.PAID);
        payment.setMethod(PaymentMethod.BANK_CARD);
        payment.setPaidAt(LocalDateTime.of(2024, 5, 1, 10, 30));
        payment.setTransactionReference("TX-100");
        Booking booking = new Booking();
        booking.setId(2L);
        payment.setBooking(booking);
        Subscription subscription = new Subscription();
        subscription.setId(3L);
        payment.setSubscription(subscription);
        Rental rental = new Rental();
        rental.setId(4L);
        payment.setRental(rental);
        CompetitionRegistration registration = new CompetitionRegistration();
        registration.setId(5L);
        payment.setCompetitionRegistration(registration);

        repo.create(payment);
        Payment loaded = repo.readById(1L).get();
        assertEquals(payment.getId(), loaded.getId());
        assertEquals(0, payment.getAmount().compareTo(loaded.getAmount()));
        assertEquals(payment.getCurrencyCode(), loaded.getCurrencyCode());
        assertEquals(payment.getStatus(), loaded.getStatus());
        assertEquals(payment.getMethod(), loaded.getMethod());
        assertEquals(payment.getPaidAt(), loaded.getPaidAt());
        assertEquals(payment.getTransactionReference(), loaded.getTransactionReference());
        assertEquals(payment.getBooking().getId(), loaded.getBooking().getId());
        assertEquals(payment.getSubscription().getId(), loaded.getSubscription().getId());
        assertEquals(payment.getRental().getId(), loaded.getRental().getId());
        assertEquals(payment.getCompetitionRegistration().getId(), loaded.getCompetitionRegistration().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
