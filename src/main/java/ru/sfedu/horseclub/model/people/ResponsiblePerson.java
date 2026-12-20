package ru.sfedu.horseclub.model.people;

import java.time.LocalDate;
import ru.sfedu.horseclub.model.LongIdentifiable;

public class ResponsiblePerson implements LongIdentifiable {
    private Long id;
    private String relationshipToClient;
    private Boolean authorizedPickup;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private Person person;
    private Client client;

    public ResponsiblePerson() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRelationshipToClient() {
        return relationshipToClient;
    }

    public void setRelationshipToClient(String relationshipToClient) {
        this.relationshipToClient = relationshipToClient;
    }

    public Boolean isAuthorizedPickup() {
        return authorizedPickup;
    }

    public void setAuthorizedPickup(Boolean authorizedPickup) {
        this.authorizedPickup = authorizedPickup;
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

    public Person getPerson() {
        return person;
    }

    public void setPerson(Person person) {
        this.person = person;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }
}
