package net.enset.notificationservice.events;

import java.time.Instant;
import java.util.UUID;

public record CreditEvent(UUID eventId, String eventType, String reference, String ownerSubject,
                          String channel, Object amount, String status, Instant submittedAt,
                          Instant decidedAt, String decisionReason) { }
