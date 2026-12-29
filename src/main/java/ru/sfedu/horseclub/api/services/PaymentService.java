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

/**
 * Сервис вариантов использования «Оплатить услуги»:
 * «Оплатить тренировку» и «Приобрести абонемент».
 */
public class PaymentService {
    private static final Logger log = LogManager.getLogger(PaymentService.class);

    private final ICrudRepository<Payment> payments;
    private final ICrudRepository<Booking> bookings;
    private final ICrudRepository<Subscription> subscriptions;
    private final ICrudRepository<Client> clients;
    private final ICrudRepository<PriceItem> priceItems;

    /**
     * Создаёт сервис оплаты.
     *
     * @param payments репозиторий платежей
     * @param bookings репозиторий записей на тренировки
     * @param subscriptions репозиторий абонементов
     * @param clients репозиторий клиентов
     * @param priceItems репозиторий позиций прайс-листа
     * @throws NullPointerException если какой-либо репозиторий равен null
     */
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

    /**
     * Оплатить тренировку по существующей записи.
     *
     * @param paymentId идентификатор создаваемого платежа
     * @param bookingId идентификатор записи на тренировку
     * @param priceItemId идентификатор позиции прайс-листа категории TRAINING_SESSION
     * @param method способ оплаты
     * @return созданный платёж в статусе PAID
     * @throws IllegalArgumentException если идентификатор не задан, объект не найден или позиция прайс-листа некорректна
     * @throws IllegalStateException если запись неактивна, уже оплачена или цена не действует
     * @throws NullPointerException если method равен null
     */
    public Payment payTraining(Long paymentId,
                               Long bookingId,
                               Long priceItemId,
                               PaymentMethod method) {
        log.debug("payTraining[0]: payment={} booking={} priceItem={} method={}", paymentId, bookingId, priceItemId, method);
        try {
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
        } catch (RuntimeException e) {
            log.error("payTraining[0]: payment={} booking={} failed", paymentId, bookingId, e);
            throw e;
        }
    }

    /**
     * Приобрести абонемент: создаёт абонемент и платёж за него.
     * Если платёж сохранить не удалось, абонемент удаляется.
     *
     * @param subscriptionId идентификатор создаваемого абонемента
     * @param paymentId идентификатор создаваемого платежа
     * @param clientId идентификатор клиента
     * @param priceItemId идентификатор позиции прайс-листа категории SUBSCRIPTION
     * @param validFrom первый день действия, не раньше сегодняшнего
     * @param validUntil последний день действия, не раньше validFrom
     * @param includedSessions количество тренировок, больше нуля
     * @param method способ оплаты
     * @return созданный платёж в статусе PAID, связанный с абонементом
     * @throws IllegalArgumentException если идентификатор не задан, объект не найден или параметры абонемента некорректны
     * @throws IllegalStateException если цена не действует
     * @throws NullPointerException если обязательный параметр равен null
     */
    public Payment buySubscription(Long subscriptionId,
                                   Long paymentId,
                                   Long clientId,
                                   Long priceItemId,
                                   LocalDate validFrom,
                                   LocalDate validUntil,
                                   Integer includedSessions,
                                   PaymentMethod method) {
        log.debug("buySubscription[1]: subscription={} payment={} client={} priceItem={} from={} until={} sessions={} method={}",
                subscriptionId, paymentId, clientId, priceItemId, validFrom, validUntil, includedSessions, method);
        try {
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
        } catch (RuntimeException e) {
            log.error("buySubscription[1]: subscription={} payment={} client={} failed", subscriptionId, paymentId, clientId, e);
            throw e;
        }
    }

    /**
     * Находит действующую позицию прайс-листа нужной категории.
     *
     * @param id идентификатор позиции
     * @param expectedCategory ожидаемая категория
     * @return найденная позиция
     * @throws IllegalArgumentException если позиция не найдена или заполнена некорректно
     * @throws IllegalStateException если позиция не действует на текущую дату
     */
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

    /**
     * Формирует оплаченный платёж без сохранения.
     *
     * @param id идентификатор платежа
     * @param method способ оплаты
     * @param priceItem позиция прайс-листа с суммой и валютой
     * @return новый платёж
     */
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

    /**
     * Проверяет, что идентификатор задан.
     *
     * @param id проверяемое значение
     * @param name имя параметра для сообщения об ошибке
     * @throws IllegalArgumentException если id равен null
     */
    private void requireId(Long id, String name) {
        if (id == null) {
            throw new IllegalArgumentException(name + " must not be null");
        }
    }
}
