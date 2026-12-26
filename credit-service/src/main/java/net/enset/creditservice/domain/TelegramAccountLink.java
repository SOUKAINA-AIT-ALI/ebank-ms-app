package net.enset.creditservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "telegram_account_links")
public class TelegramAccountLink {
    @Id
    @Column(length = 100, nullable = false, updatable = false)
    private String telegramChatId;

    @Column(nullable = false, length = 100, unique = true)
    private String ownerSubject;

    @Column(nullable = false)
    private Instant linkedAt;

    protected TelegramAccountLink() {
    }

    public TelegramAccountLink(String telegramChatId, String ownerSubject, Instant linkedAt) {
        this.telegramChatId = telegramChatId;
        this.ownerSubject = ownerSubject;
        this.linkedAt = linkedAt;
    }

    public String getTelegramChatId() { return telegramChatId; }
    public String getOwnerSubject() { return ownerSubject; }
    public Instant getLinkedAt() { return linkedAt; }
}
