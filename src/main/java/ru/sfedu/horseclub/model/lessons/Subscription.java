package ru.sfedu.horseclub.model.lessons;

import java.time.LocalDate;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.people.Client;

public class Subscription implements LongIdentifiable {
    private Long id;
    private LocalDate purchasedOn;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private Integer includedSessions;
    private SubscriptionStatus status;
    private String terms;
    private Client client;

    public Subscription() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getPurchasedOn() {
        return purchasedOn;
    }

    public void setPurchasedOn(LocalDate purchasedOn) {
        this.purchasedOn = purchasedOn;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDate validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }

    public Integer getIncludedSessions() {
        return includedSessions;
    }

    public void setIncludedSessions(Integer includedSessions) {
        this.includedSessions = includedSessions;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public void setStatus(SubscriptionStatus status) {
        this.status = status;
    }

    public String getTerms() {
        return terms;
    }

    public void setTerms(String terms) {
        this.terms = terms;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }
}
