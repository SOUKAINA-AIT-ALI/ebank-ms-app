package net.enset.creditservice.api;

import net.enset.creditservice.domain.CreditChannel;
import net.enset.creditservice.domain.CreditRequest;
import net.enset.creditservice.domain.CreditRequestStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditRequestView(
        String reference,
        String ownerSubject,
        BigDecimal amount,
        int durationMonths,
        CreditChannel channel,
        CreditRequestStatus status,
        Instant submittedAt,
        Instant decidedAt,
        String decisionReason) {

    public static CreditRequestView from(CreditRequest request) {
        return new CreditRequestView(request.getReference(), request.getOwnerSubject(), request.getAmount(), request.getDurationMonths(),
                request.getChannel(), request.getStatus(), request.getSubmittedAt(), request.getDecidedAt(),
                request.getDecisionReason());
    }
}
