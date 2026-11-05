package dev.hrutishaa.tokenspend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "usage_events",
        uniqueConstraints = @UniqueConstraint(name = "uk_usage_project_request", columnNames = {"project", "requestId"}),
        indexes = {
                @Index(name = "idx_usage_project_time", columnList = "project, occurredAt"),
                @Index(name = "idx_usage_occurred", columnList = "occurredAt")
        })
public class UsageEvent {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String project;

    @Column(nullable = false, length = 60)
    private String provider;

    @Column(nullable = false, length = 120)
    private String model;

    @Column(nullable = false)
    private int promptTokens;

    @Column(nullable = false)
    private int completionTokens;

    @Column(nullable = false)
    private int cachedPromptTokens;

    @Column(nullable = false)
    private int systemPromptTokens;

    @Column(length = 128)
    private String promptHash;

    private Long promptSimhash;

    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal estimatedCostUsd;

    @Column(nullable = false)
    private boolean pricedWithDefault;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(nullable = false)
    private Instant ingestedAt;

    @Column(length = 120)
    private String requestId;

    protected UsageEvent() {
    }

    public UsageEvent(
            UUID id,
            String project,
            String provider,
            String model,
            int promptTokens,
            int completionTokens,
            int cachedPromptTokens,
            int systemPromptTokens,
            String promptHash,
            Long promptSimhash,
            BigDecimal estimatedCostUsd,
            boolean pricedWithDefault,
            Instant occurredAt,
            Instant ingestedAt,
            String requestId) {
        this.id = id;
        this.project = project;
        this.provider = provider;
        this.model = model;
        this.promptTokens = promptTokens;
        this.completionTokens = completionTokens;
        this.cachedPromptTokens = cachedPromptTokens;
        this.systemPromptTokens = systemPromptTokens;
        this.promptHash = promptHash;
        this.promptSimhash = promptSimhash;
        this.estimatedCostUsd = estimatedCostUsd;
        this.pricedWithDefault = pricedWithDefault;
        this.occurredAt = occurredAt;
        this.ingestedAt = ingestedAt;
        this.requestId = requestId;
    }

    public UUID getId() {
        return id;
    }

    public String getProject() {
        return project;
    }

    public String getProvider() {
        return provider;
    }

    public String getModel() {
        return model;
    }

    public int getPromptTokens() {
        return promptTokens;
    }

    public int getCompletionTokens() {
        return completionTokens;
    }

    public int getCachedPromptTokens() {
        return cachedPromptTokens;
    }

    public int getSystemPromptTokens() {
        return systemPromptTokens;
    }

    public String getPromptHash() {
        return promptHash;
    }

    public Long getPromptSimhash() {
        return promptSimhash;
    }

    public BigDecimal getEstimatedCostUsd() {
        return estimatedCostUsd;
    }

    public boolean isPricedWithDefault() {
        return pricedWithDefault;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getIngestedAt() {
        return ingestedAt;
    }

    public String getRequestId() {
        return requestId;
    }
}
