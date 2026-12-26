package net.enset.notificationservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "client_notifications")
public class Notification {
    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String eventId;
    @Column(nullable = false, length = 40)
    private String creditReference;
    @Column(nullable = false, length = 100)
    private String ownerSubject;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(nullable = false, length = 500)
    private String message;
    @Column(nullable = false)
    private Instant createdAt;

    protected Notification() { }

    public Notification(String eventId, String creditReference, String ownerSubject, String status,
                        String message, Instant createdAt) {
        this.eventId = eventId;
        this.creditReference = creditReference;
        this.ownerSubject = ownerSubject;
        this.status = status;
        this.message = message;
        this.createdAt = createdAt;
    }

    public String getEventId() { return eventId; }
    public String getCreditReference() { return creditReference; }
    public String getOwnerSubject() { return ownerSubject; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
