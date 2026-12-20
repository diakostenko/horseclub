package ru.sfedu.horseclub.model.people;

import java.math.BigDecimal;
import java.time.LocalDate;
import ru.sfedu.horseclub.model.LongIdentifiable;

public class InsurancePolicy implements LongIdentifiable {
    private Long id;
    private String policyNumber;
    private String providerName;
    private InsuranceType policyType;
    private LocalDate coverageStart;
    private LocalDate coverageEnd;
    private BigDecimal coverageLimit;
    private Instructor insuredInstructor;

    public InsurancePolicy() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public void setPolicyNumber(String policyNumber) {
        this.policyNumber = policyNumber;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public InsuranceType getPolicyType() {
        return policyType;
    }

    public void setPolicyType(InsuranceType policyType) {
        this.policyType = policyType;
    }

    public LocalDate getCoverageStart() {
        return coverageStart;
    }

    public void setCoverageStart(LocalDate coverageStart) {
        this.coverageStart = coverageStart;
    }

    public LocalDate getCoverageEnd() {
        return coverageEnd;
    }

    public void setCoverageEnd(LocalDate coverageEnd) {
        this.coverageEnd = coverageEnd;
    }

    public BigDecimal getCoverageLimit() {
        return coverageLimit;
    }

    public void setCoverageLimit(BigDecimal coverageLimit) {
        this.coverageLimit = coverageLimit;
    }

    public Instructor getInsuredInstructor() {
        return insuredInstructor;
    }

    public void setInsuredInstructor(Instructor insuredInstructor) {
        this.insuredInstructor = insuredInstructor;
    }
}
