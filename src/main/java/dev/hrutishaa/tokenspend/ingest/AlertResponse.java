package dev.hrutishaa.tokenspend.ingest;

import dev.hrutishaa.tokenspend.domain.AlertStatus;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.Severity;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AlertResponse(
        UUID id,
        RuleCode rule,
        Severity severity,
        String message,
        UUID usageEventId,
        String project,
        String model,
        BigDecimal estimatedWasteUsd,
        AlertStatus status,
        Instant occurredAt,
        Instant createdAt,
        Instant acknowledgedAt) {

    public static AlertResponse from(WasteAlert alert) {
        return new AlertResponse(
                alert.getId(),
                alert.getRuleCode(),
                alert.getSeverity(),
                alert.getMessage(),
                alert.getUsageEventId(),
                alert.getProject(),
                alert.getModel(),
                alert.getEstimatedWasteUsd(),
                alert.getStatus(),
                alert.getOccurredAt(),
                alert.getCreatedAt(),
                alert.getAcknowledgedAt());
    }
}
