package ru.sfedu.horseclub.api.services;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class PaymentService {
    private static final Logger log = LogManager.getLogger(PaymentService.class);

    private final ICrudRepository<Payment> payments;
    private final ICrudRepository<Booking> bookings;
    private final ICrudRepository<Subscription> subscriptions;
    private final ICrudRepository<Client> clients;
    private final ICrudRepository<PriceItem> priceItems;

    public PaymentService(ICrudRepository<Payment> payments,
                          ICrudRepository<Booking> bookings,
                          ICrudRepository<Subscription> subscriptions,
                          ICrudRepository<Client> clients,
                          ICrudRepository<PriceItem> priceItems) {
        this.payments = Objects.requireNonNull(payments, "payments repository must not be null");
        this.bookings = Objects.requireNonNull(bookings, "bookings repository must not be null");
        this.subscriptions = Objects.requireNonNull(subscriptions, "subscriptions repository must not be null");
        this.clients = Objects.requireNonNull(clients, "clients repository must not be null");
        this.priceItems = Objects.requireNonNull(priceItems, "price items repository must not be null");
    }

    public Payment payTraining(Long paymentId,
                               Long bookingId,
                               Long priceItemId,
                               PaymentMethod method) {
        requireId(paymentId, "paymentId");
        requireId(bookingId, "bookingId");
        requireId(priceItemId, "priceItemId");
        Objects.requireNonNull(method, "payment method must not be null");

        Booking booking = bookings.readById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.NO_SHOW) {
            throw new IllegalStateException("Cannot pay for an inactive booking: " + bookingId);
        }
        boolean alreadyPaid = payments.readAll().stream()
                .filter(payment -> payment.getStatus() == PaymentStatus.PAID)
                .anyMatch(payment -> payment.getBooking() != null
                        && bookingId.equals(payment.getBooking().getId()));
        if (alreadyPaid) {
            throw new IllegalStateException("Booking is already paid: " + bookingId);
        }

        PriceItem priceItem = priceItem(priceItemId, PriceCategory.TRAINING_SESSION);
        Payment payment = createPayment(paymentId, method, priceItem);
        payment.setBooking(booking);
        payments.create(payment);
        log.info("payTraining[0]: payment={} booking={} amount={}",
                paymentId, bookingId, payment.getAmount());
        return payment;
    }

    public Payment buySubscription(Long subscriptionId,
                                   Long paymentId,
                                   Long clientId,
                                   Long priceItemId,
                                   LocalDate validFrom,
                                   LocalDate validUntil,
                                   Integer includedSessions,
                                   PaymentMethod method) {
        requireId(subscriptionId, "subscriptionId");
        requireId(paymentId, "paymentId");
        requireId(clientId, "clientId");
        requireId(priceItemId, "priceItemId");
        Objects.requireNonNull(validFrom, "validFrom must not be null");
        Objects.requireNonNull(validUntil, "validUntil must not be null");
        Objects.requireNonNull(includedSessions, "includedSessions must not be null");
        Objects.requireNonNull(method, "payment method must not be null");
        if (validFrom.isAfter(validUntil) || validFrom.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Subscription validity interval is invalid");
        }
        if (includedSessions <= 0) {
            throw new IllegalArgumentException("includedSessions must be positive");
        }

        Client client = clients.readById(clientId)
                .orElseThrow(() -> new IllegalArgumentException("Client not found: " + clientId));
        PriceItem priceItem = priceItem(priceItemId, PriceCategory.SUBSCRIPTION);

        Subscription subscription = new Subscription();
        subscription.setId(subscriptionId);
        subscription.setPurchasedOn(LocalDate.now());
        subscription.setValidFrom(validFrom);
        subscription.setValidUntil(validUntil);
        subscription.setIncludedSessions(includedSessions);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setClient(client);

        Payment payment = createPayment(paymentId, method, priceItem);
        payment.setSubscription(subscription);
        subscriptions.create(subscription);
        try {
            payments.create(payment);
        } catch (RuntimeException paymentFailure) {
            try {
                if (!subscriptions.deleteById(subscriptionId)) {
                    paymentFailure.addSuppressed(
                            new RepositoryException("Could not roll back subscription " + subscriptionId));
                }
            } catch (RuntimeException rollbackFailure) {
                paymentFailure.addSuppressed(rollbackFailure);
            }
            throw paymentFailure;
        }
        log.info("buySubscription[1]: subscription={} payment={} client={} amount={}",
                subscriptionId, paymentId, clientId, payment.getAmount());
        return payment;
    }

    private PriceItem priceItem(Long id, PriceCategory expectedCategory) {
        PriceItem priceItem = priceItems.readById(id)
                .orElseThrow(() -> new IllegalArgumentException("Price item not found: " + id));
        if (priceItem.getCategory() != expectedCategory) {
            throw new IllegalArgumentException("Price item has wrong category: " + id);
        }
        if (priceItem.getUnitPrice() == null || priceItem.getUnitPrice().signum() <= 0) {
            throw new IllegalArgumentException("Price item must have a positive unit price: " + id);
        }
        LocalDate today = LocalDate.now();
        if ((priceItem.getValidFrom() != null && priceItem.getValidFrom().isAfter(today))
                || (priceItem.getValidUntil() != null && priceItem.getValidUntil().isBefore(today))) {
            throw new IllegalStateException("Price item is not currently valid: " + id);
        }
        if (priceItem.getCurrencyCode() == null || priceItem.getCurrencyCode().trim().isEmpty()) {
            throw new IllegalArgumentException("Price item currency must not be empty: " + id);
        }
        return priceItem;
    }

    private Payment createPayment(Long id, PaymentMethod method, PriceItem priceItem) {
        Payment payment = new Payment();
        payment.setId(id);
        payment.setAmount(priceItem.getUnitPrice());
        payment.setCurrencyCode(priceItem.getCurrencyCode());
        payment.setStatus(PaymentStatus.PAID);
        payment.setMethod(method);
        payment.setPaidAt(LocalDateTime.now());
        payment.setTransactionReference("local-" + UUID.randomUUID());
        return payment;
    }

    private void requireId(Long id, String name) {
        if (id == null) {
            throw new IllegalArgumentException(name + " must not be null");
        }
    }
}
