package net.enset.creditservice.api;

public record CreditDashboardView(
        long pendingCount,
        long approvedCount,
        long rejectedCount,
        double averageDecisionHours,
        long processedCount) {
}
