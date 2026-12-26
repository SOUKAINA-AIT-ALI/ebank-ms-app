package net.enset.creditservice.events;

import net.enset.creditservice.domain.CreditChannel;
import net.enset.creditservice.domain.CreditRequest;
import net.enset.creditservice.domain.CreditRequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreditDomainEvent(
        UUID eventId,
        EventType eventType,
        String reference,
        String ownerSubject,
        CreditChannel channel,
        BigDecimal amount,
        CreditRequestStatus status,
        Instant submittedAt,
        Instant decidedAt,
        String decisionReason) {

    public enum EventType { CREATED, DECIDED }

    public static CreditDomainEvent created(CreditRequest request) {
        return from(request, EventType.CREATED);
    }

    public static CreditDomainEvent decided(CreditRequest request) {
        return from(request, EventType.DECIDED);
    }

    private static CreditDomainEvent from(CreditRequest request, EventType type) {
        return new CreditDomainEvent(UUID.randomUUID(), type, request.getReference(), request.getOwnerSubject(),
                request.getChannel(), request.getAmount(), request.getStatus(), request.getSubmittedAt(),
                request.getDecidedAt(), request.getDecisionReason());
    }
}
