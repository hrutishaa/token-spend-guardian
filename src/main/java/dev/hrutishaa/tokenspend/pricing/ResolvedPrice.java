package dev.hrutishaa.tokenspend.pricing;

import dev.hrutishaa.tokenspend.config.GuardianProperties;

public record ResolvedPrice(GuardianProperties.ModelPrice price, boolean usedDefault) {
}
