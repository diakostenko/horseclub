package ru.sfedu.horseclub.api.services;

import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.lessons.SubscriptionStatus;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Payment;
import ru.sfedu.horseclub.model.services.PaymentMethod;
import ru.sfedu.horseclub.model.services.PaymentStatus;
import ru.sfedu.horseclub.model.services.PriceCategory;
import ru.sfedu.horseclub.model.services.PriceItem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

public class PaymentServiceTest {
    private final TestRepository<Payment> payments = new TestRepository<>();
    private final TestRepository<Booking> bookings = new TestRepository<>();
    private final TestRepository<Subscription> subscriptions = new TestRepository<>();
    private final TestRepository<Client> clients = new TestRepository<>();
    private final TestRepository<PriceItem> priceItems = new TestRepository<>();
    private PaymentService service;

    @Before
    public void setUp() {
        service = new PaymentService(payments, bookings, subscriptions, clients, priceItems);
        clients.create(client(1L));
        bookings.create(booking(2L, BookingStatus.CONFIRMED));
        priceItems.create(priceItem(3L, PriceCategory.TRAINING_SESSION));
        priceItems.create(priceItem(4L, PriceCategory.SUBSCRIPTION));
    }

    @Test
    public void payTrainingCreatesPaidPaymentAtConfiguredPrice() {
        Payment payment = service.payTraining(10L, 2L, 3L, PaymentMethod.CASH);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(new BigDecimal("25.00"), payment.getAmount());
        assertEquals("USD", payment.getCurrencyCode());
        assertEquals(Long.valueOf(2L), payment.getBooking().getId());
        assertNotNull(payment.getPaidAt());
        assertEquals(payment, payments.readById(10L).orElseThrow());
    }

    @Test
    public void cannotPayCancelledBookingOrPayItTwice() {
        Booking booking = bookings.readById(2L).orElseThrow();
        booking.setStatus(BookingStatus.CANCELLED);
        bookings.update(booking);
        assertThrows(IllegalStateException.class,
                () -> service.payTraining(10L, 2L, 3L, PaymentMethod.CASH));

        booking.setStatus(BookingStatus.CONFIRMED);
        bookings.update(booking);
        service.payTraining(10L, 2L, 3L, PaymentMethod.CASH);
        assertThrows(IllegalStateException.class,
                () -> service.payTraining(11L, 2L, 3L, PaymentMethod.CASH));
    }

    @Test
    public void buySubscriptionCreatesSubscriptionAndPaidPayment() {
        LocalDate validFrom = LocalDate.now().plusDays(1);
        LocalDate validUntil = validFrom.plusMonths(1);

        Payment payment = service.buySubscription(20L, 21L, 1L, 4L,
                validFrom, validUntil, 10, PaymentMethod.BANK_CARD);

        Subscription subscription = subscriptions.readById(20L).orElseThrow();
        assertEquals(SubscriptionStatus.ACTIVE, subscription.getStatus());
        assertEquals(Long.valueOf(1L), subscription.getClient().getId());
        assertEquals(Integer.valueOf(10), subscription.getIncludedSessions());
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(Long.valueOf(20L), payment.getSubscription().getId());
    }

    @Test
    public void failedPaymentRollsBackNewSubscription() {
        payments.failCreate = true;

        assertThrows(RepositoryException.class, () -> service.buySubscription(20L, 21L, 1L, 4L,
                LocalDate.now(), LocalDate.now().plusMonths(1), 10, PaymentMethod.ONLINE));
        assertEquals(Optional.empty(), subscriptions.readById(20L));
    }

    @Test
    public void rejectsPriceItemsForAnotherServiceCategory() {
        assertThrows(IllegalArgumentException.class,
                () -> service.payTraining(10L, 2L, 4L, PaymentMethod.CASH));
    }

    private Client client(long id) {
        Client client = new Client();
        client.setId(id);
        return client;
    }

    private Booking booking(long id, BookingStatus status) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setStatus(status);
        return booking;
    }

    private PriceItem priceItem(long id, PriceCategory category) {
        PriceItem item = new PriceItem();
        item.setId(id);
        item.setCategory(category);
        item.setUnitPrice(new BigDecimal("25.00"));
        item.setCurrencyCode("USD");
        item.setValidFrom(LocalDate.now().minusDays(1));
        item.setValidUntil(LocalDate.now().plusDays(30));
        return item;
    }

    private static class TestRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
        private final List<T> entities = new ArrayList<>();
        private boolean failCreate;

        @Override
        public void create(T entity) {
            if (failCreate) {
                throw new RepositoryException("create failed");
            }
            if (readById(entity.getId()).isPresent()) {
                throw new RepositoryException("duplicate id");
            }
            entities.add(entity);
        }

        @Override
        public Optional<T> readById(Long id) {
            return entities.stream().filter(entity -> entity.getId().equals(id)).findFirst();
        }

        @Override
        public List<T> readAll() {
            return new ArrayList<>(entities);
        }

        @Override
        public boolean update(T entity) {
            for (int i = 0; i < entities.size(); i++) {
                if (entities.get(i).getId().equals(entity.getId())) {
                    entities.set(i, entity);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(Long id) {
            return entities.removeIf(entity -> entity.getId().equals(id));
        }

        @Override
        public void close() {
        }
    }
}
