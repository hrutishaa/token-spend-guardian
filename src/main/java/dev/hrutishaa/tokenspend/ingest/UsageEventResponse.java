package dev.hrutishaa.tokenspend.ingest;

import com.fasterxml.jackson.annotation.JsonInclude;
import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import dev.hrutishaa.tokenspend.fingerprint.SimHashes;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UsageEventResponse(
        UUID id,
        String project,
        String provider,
        String model,
        int promptTokens,
        int completionTokens,
        int cachedPromptTokens,
        int systemPromptTokens,
        String promptHash,
        String promptSimhash,
        BigDecimal estimatedCostUsd,
        boolean pricedWithDefault,
        Instant occurredAt,
        Instant ingestedAt,
        String requestId,
        @JsonInclude(JsonInclude.Include.NON_NULL) Boolean replay,
        List<AlertResponse> alerts) {

    public UsageEventResponse {
        alerts = alerts == null ? List.of() : List.copyOf(alerts);
    }

    public static UsageEventResponse from(UsageEvent event, Boolean replay, List<WasteAlert> alerts) {
        return new UsageEventResponse(
                event.getId(),
                event.getProject(),
                event.getProvider(),
                event.getModel(),
                event.getPromptTokens(),
                event.getCompletionTokens(),
                event.getCachedPromptTokens(),
                event.getSystemPromptTokens(),
                event.getPromptHash(),
                SimHashes.toHex(event.getPromptSimhash()),
                event.getEstimatedCostUsd(),
                event.isPricedWithDefault(),
                event.getOccurredAt(),
                event.getIngestedAt(),
                event.getRequestId(),
                replay,
                alerts.stream().map(AlertResponse::from).toList());
    }
}
