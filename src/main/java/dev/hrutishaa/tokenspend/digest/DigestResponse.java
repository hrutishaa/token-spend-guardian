package dev.hrutishaa.tokenspend.digest;

import com.fasterxml.jackson.annotation.JsonInclude;
import dev.hrutishaa.tokenspend.domain.DigestPeriod;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DigestResponse(
        @JsonInclude(JsonInclude.Include.NON_NULL) UUID id,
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
        List<SliceResponse> byModel,
        List<SliceResponse> byProject,
        List<SliceResponse> byRule,
        Instant generatedAt) {

    public DigestResponse {
        byModel = byModel == null ? List.of() : List.copyOf(byModel);
        byProject = byProject == null ? List.of() : List.copyOf(byProject);
        byRule = byRule == null ? List.of() : List.copyOf(byRule);
    }
}
