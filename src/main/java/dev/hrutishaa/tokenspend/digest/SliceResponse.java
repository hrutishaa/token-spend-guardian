package dev.hrutishaa.tokenspend.digest;

import java.math.BigDecimal;

public record SliceResponse(String key, long callCount, BigDecimal estimatedCostUsd, BigDecimal estimatedWasteUsd) {
}
