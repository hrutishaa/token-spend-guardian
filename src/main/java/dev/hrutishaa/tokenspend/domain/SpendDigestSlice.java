package dev.hrutishaa.tokenspend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "spend_digest_slices", indexes = @Index(name = "idx_digest_slice", columnList = "digestId"))
public class SpendDigestSlice {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID digestId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SliceDimension dimension;

    @Column(name = "slice_key", nullable = false, length = 120)
    private String sliceKey;

    @Column(nullable = false)
    private long callCount;

    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal estimatedCostUsd;

    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal estimatedWasteUsd;

    protected SpendDigestSlice() {
    }

    public SpendDigestSlice(
            UUID id,
            UUID digestId,
            SliceDimension dimension,
            String sliceKey,
            long callCount,
            BigDecimal estimatedCostUsd,
            BigDecimal estimatedWasteUsd) {
        this.id = id;
        this.digestId = digestId;
        this.dimension = dimension;
        this.sliceKey = sliceKey;
        this.callCount = callCount;
        this.estimatedCostUsd = estimatedCostUsd;
        this.estimatedWasteUsd = estimatedWasteUsd;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDigestId() {
        return digestId;
    }

    public SliceDimension getDimension() {
        return dimension;
    }

    public String getSliceKey() {
        return sliceKey;
    }

    public long getCallCount() {
        return callCount;
    }

    public BigDecimal getEstimatedCostUsd() {
        return estimatedCostUsd;
    }

    public BigDecimal getEstimatedWasteUsd() {
        return estimatedWasteUsd;
    }
}
