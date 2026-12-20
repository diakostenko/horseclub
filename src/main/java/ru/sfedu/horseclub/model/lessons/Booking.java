package ru.sfedu.horseclub.model.lessons;

import java.time.LocalDateTime;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.people.Client;

public class Booking implements LongIdentifiable {
    private Long id;
    private LocalDateTime createdAt;
    private BookingStatus status;
    private LocalDateTime cancelledAt;
    private String cancellationReason;
    private Client client;
    private TrainingSession training;
    private Subscription subscription;

    public Booking() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public TrainingSession getTraining() {
        return training;
    }

    public void setTraining(TrainingSession training) {
        this.training = training;
    }

    public Subscription getSubscription() {
        return subscription;
    }

    public void setSubscription(Subscription subscription) {
        this.subscription = subscription;
    }
}
