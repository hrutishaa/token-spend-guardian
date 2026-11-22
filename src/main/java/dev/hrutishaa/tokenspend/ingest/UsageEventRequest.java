package dev.hrutishaa.tokenspend.ingest;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record UsageEventRequest(
        @NotBlank @Size(max = 120) String project,
        @NotBlank @Size(max = 60) String provider,
        @NotBlank @Size(max = 120) String model,
        @NotNull @PositiveOrZero @Max(10_000_000) Integer promptTokens,
        @NotNull @PositiveOrZero @Max(10_000_000) Integer completionTokens,
        @PositiveOrZero @Max(10_000_000) Integer cachedPromptTokens,
        @PositiveOrZero @Max(10_000_000) Integer systemPromptTokens,
        @Size(max = 128) String promptHash,
        @Pattern(regexp = "^(0x|0X)?[0-9a-fA-F]{1,16}$", message = "must be a 64-bit hex simhash")
        String promptSimhash,
        @NotNull Instant occurredAt,
        @Size(max = 120) String requestId) {
}
