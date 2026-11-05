package dev.hrutishaa.tokenspend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "waste_alerts",
        indexes = {
                @Index(name = "idx_alert_event", columnList = "usageEventId"),
                @Index(name = "idx_alert_status", columnList = "status, createdAt"),
                @Index(name = "idx_alert_occurred", columnList = "occurredAt")
        })
public class WasteAlert {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private RuleCode ruleCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(nullable = false)
    private UUID usageEventId;

    @Column(nullable = false, length = 120)
    private String project;

    @Column(nullable = false, length = 120)
    private String model;

    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal estimatedWasteUsd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertStatus status;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant acknowledgedAt;

    protected WasteAlert() {
    }

    public WasteAlert(
            UUID id,
            RuleCode ruleCode,
            Severity severity,
            String message,
            UUID usageEventId,
            String project,
            String model,
            BigDecimal estimatedWasteUsd,
            Instant occurredAt,
            Instant createdAt) {
        this.id = id;
        this.ruleCode = ruleCode;
        this.severity = severity;
        this.message = message;
        this.usageEventId = usageEventId;
        this.project = project;
        this.model = model;
        this.estimatedWasteUsd = estimatedWasteUsd;
        this.status = AlertStatus.OPEN;
        this.occurredAt = occurredAt;
        this.createdAt = createdAt;
    }

    public void acknowledge(Instant when) {
        if (status == AlertStatus.ACKNOWLEDGED) {
            return;
        }
        status = AlertStatus.ACKNOWLEDGED;
        acknowledgedAt = when;
    }

    public UUID getId() {
        return id;
    }

    public RuleCode getRuleCode() {
        return ruleCode;
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getMessage() {
        return message;
    }

    public UUID getUsageEventId() {
        return usageEventId;
    }

    public String getProject() {
        return project;
    }

    public String getModel() {
        return model;
    }

    public BigDecimal getEstimatedWasteUsd() {
        return estimatedWasteUsd;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }
}
