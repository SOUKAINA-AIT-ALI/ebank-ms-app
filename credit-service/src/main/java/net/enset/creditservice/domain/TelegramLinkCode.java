package net.enset.creditservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "telegram_link_codes")
public class TelegramLinkCode {
    @Id
    @Column(length = 6, nullable = false, updatable = false)
    private String code;

    @Column(nullable = false, length = 100)
    private String ownerSubject;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant consumedAt;

    protected TelegramLinkCode() {
    }

    public TelegramLinkCode(String code, String ownerSubject, Instant expiresAt) {
        this.code = code;
        this.ownerSubject = ownerSubject;
        this.expiresAt = expiresAt;
    }

    public boolean isUsableAt(Instant now) {
        return consumedAt == null && expiresAt.isAfter(now);
    }

    public void consume(Instant at) {
        this.consumedAt = at;
    }

    public String getCode() { return code; }
    public String getOwnerSubject() { return ownerSubject; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getConsumedAt() { return consumedAt; }
}
