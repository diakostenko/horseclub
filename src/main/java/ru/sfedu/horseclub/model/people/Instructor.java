package ru.sfedu.horseclub.model.people;

import java.time.LocalDate;
import java.util.List;
import ru.sfedu.horseclub.model.LongIdentifiable;

public class Instructor implements LongIdentifiable {
    private Long id;
    private String qualification;
    private List<String> specialties;
    private String certificateNumber;
    private LocalDate activeSince;
    private Integer maximumGroupSize;
    private Person person;

    public Instructor() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public List<String> getSpecialties() {
        return specialties;
    }

    public void setSpecialties(List<String> specialties) {
        this.specialties = specialties;
    }

    public String getCertificateNumber() {
        return certificateNumber;
    }

    public void setCertificateNumber(String certificateNumber) {
        this.certificateNumber = certificateNumber;
    }

    public LocalDate getActiveSince() {
        return activeSince;
    }

    public void setActiveSince(LocalDate activeSince) {
        this.activeSince = activeSince;
    }

    public Integer getMaximumGroupSize() {
        return maximumGroupSize;
    }

    public void setMaximumGroupSize(Integer maximumGroupSize) {
        this.maximumGroupSize = maximumGroupSize;
    }

    public Person getPerson() {
        return person;
    }

    public void setPerson(Person person) {
        this.person = person;
    }
}
