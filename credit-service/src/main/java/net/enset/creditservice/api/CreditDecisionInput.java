package net.enset.creditservice.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.enset.creditservice.domain.CreditRequestStatus;

public record CreditDecisionInput(
        @NotNull CreditRequestStatus status,
        @Size(max = 500) String reason) {
}
