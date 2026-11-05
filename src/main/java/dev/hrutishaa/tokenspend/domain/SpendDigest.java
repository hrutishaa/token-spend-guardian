package dev.hrutishaa.tokenspend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "spend_digests",
        uniqueConstraints = @UniqueConstraint(name = "uk_digest_period", columnNames = {"period", "periodStart"}))
public class SpendDigest {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DigestPeriod period;

    @Column(nullable = false)
    private LocalDate periodStart;

    @Column(nullable = false)
    private Instant rangeStart;

    @Column(nullable = false)
    private Instant rangeEnd;

    @Column(nullable = false)
    private long callCount;

    @Column(nullable = false)
    private long promptTokens;

    @Column(nullable = false)
    private long completionTokens;

    @Column(nullable = false)
    private long cachedPromptTokens;

    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal estimatedCostUsd;

    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal estimatedWasteUsd;

    @Column(nullable = false)
    private long alertCount;

    @Column(nullable = false)
    private Instant generatedAt;

    protected SpendDigest() {
    }

    public SpendDigest(
            UUID id,
            DigestPeriod period,
            LocalDate periodStart,
            Instant rangeStart,
            Instant rangeEnd,
            long callCount,
            long promptTokens,
            long completionTokens,
            long cachedPromptTokens,
            BigDecimal estimatedCostUsd,
            BigDecimal estimatedWasteUsd,
            long alertCount,
            Instant generatedAt) {
        this.id = id;
        this.period = period;
        this.periodStart = periodStart;
        this.rangeStart = rangeStart;
        this.rangeEnd = rangeEnd;
        this.callCount = callCount;
        this.promptTokens = promptTokens;
        this.completionTokens = completionTokens;
        this.cachedPromptTokens = cachedPromptTokens;
        this.estimatedCostUsd = estimatedCostUsd;
        this.estimatedWasteUsd = estimatedWasteUsd;
        this.alertCount = alertCount;
        this.generatedAt = generatedAt;
    }

    public UUID getId() {
        return id;
    }

    public DigestPeriod getPeriod() {
        return period;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public Instant getRangeStart() {
        return rangeStart;
    }

    public Instant getRangeEnd() {
        return rangeEnd;
    }

    public long getCallCount() {
        return callCount;
    }

    public long getPromptTokens() {
        return promptTokens;
    }

    public long getCompletionTokens() {
        return completionTokens;
    }

    public long getCachedPromptTokens() {
        return cachedPromptTokens;
    }

    public BigDecimal getEstimatedCostUsd() {
        return estimatedCostUsd;
    }

    public BigDecimal getEstimatedWasteUsd() {
        return estimatedWasteUsd;
    }

    public long getAlertCount() {
        return alertCount;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }
}
