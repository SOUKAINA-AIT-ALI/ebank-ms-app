package net.enset.creditservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_requests")
public class CreditRequest {
    @Id
    @Column(length = 40, nullable = false, updatable = false)
    private String reference;

    @Column(nullable = false, length = 100)
    private String ownerSubject;

    @Column(length = 180)
    private String ownerEmail;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private int durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditRequestStatus status;

    @Column(nullable = false)
    private Instant submittedAt;

    private Instant decidedAt;

    @Column(length = 100)
    private String decidedBy;

    @Column(length = 500)
    private String decisionReason;

    protected CreditRequest() {
    }

    public CreditRequest(String reference, String ownerSubject, String ownerEmail, BigDecimal amount,
                         int durationMonths, CreditChannel channel, Instant submittedAt) {
        this.reference = reference;
        this.ownerSubject = ownerSubject;
        this.ownerEmail = ownerEmail;
        this.amount = amount;
        this.durationMonths = durationMonths;
        this.channel = channel;
        this.status = CreditRequestStatus.PENDING;
        this.submittedAt = submittedAt;
    }

    public void decide(CreditRequestStatus decision, String advisorSubject, String reason, Instant at) {
        if (status != CreditRequestStatus.PENDING) {
            throw new IllegalStateException("Cette demande a déjà été traitée.");
        }
        if (decision == CreditRequestStatus.PENDING) {
            throw new IllegalArgumentException("La décision doit être acceptée ou refusée.");
        }
        this.status = decision;
        this.decidedBy = advisorSubject;
        this.decisionReason = reason;
        this.decidedAt = at;
    }

    public String getReference() { return reference; }
    public String getOwnerSubject() { return ownerSubject; }
    public String getOwnerEmail() { return ownerEmail; }
    public BigDecimal getAmount() { return amount; }
    public int getDurationMonths() { return durationMonths; }
    public CreditChannel getChannel() { return channel; }
    public CreditRequestStatus getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecidedBy() { return decidedBy; }
    public String getDecisionReason() { return decisionReason; }
}
