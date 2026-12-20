package ru.sfedu.horseclub.model.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.Subscription;

public class Payment implements LongIdentifiable {
    private Long id;
    private BigDecimal amount;
    private String currencyCode;
    private PaymentStatus status;
    private PaymentMethod method;
    private LocalDateTime paidAt;
    private String transactionReference;
    private Booking booking;
    private Subscription subscription;
    private Rental rental;
    private CompetitionRegistration competitionRegistration;

    public Payment() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public void setMethod(PaymentMethod method) {
        this.method = method;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public Subscription getSubscription() {
        return subscription;
    }

    public void setSubscription(Subscription subscription) {
        this.subscription = subscription;
    }

    public Rental getRental() {
        return rental;
    }

    public void setRental(Rental rental) {
        this.rental = rental;
    }

    public CompetitionRegistration getCompetitionRegistration() {
        return competitionRegistration;
    }

    public void setCompetitionRegistration(CompetitionRegistration competitionRegistration) {
        this.competitionRegistration = competitionRegistration;
    }
}
