package net.enset.creditservice.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreditRequestInput(
        @NotNull @DecimalMin(value = "100.00", message = "Le montant minimal est 100.") BigDecimal amount,
        @Min(value = 1, message = "La durée minimale est 1 mois.")
        @Max(value = 360, message = "La durée maximale est 360 mois.") int durationMonths) {
}
