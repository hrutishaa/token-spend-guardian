package dev.hrutishaa.tokenspend.config;

import java.math.BigDecimal;
import java.time.ZoneId;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

@Component
public class GuardianConfigurationGuard {

    public GuardianConfigurationGuard(GuardianProperties properties) {
        GuardianProperties.Rules rules = properties.getRules();
        int maxSystem = rules.getHugeSystemPrompt().getMaxSystemPromptTokens();
        if (maxSystem < 0) {
            throw new IllegalStateException("guardian.rules.huge-system-prompt.max-system-prompt-tokens must be >= 0");
        }
        int distance = rules.getNearDuplicate().getMaxHammingDistance();
        if (distance < 0 || distance > 64) {
            throw new IllegalStateException("guardian.rules.near-duplicate.max-hamming-distance must be between 0 and 64");
        }
        if (rules.getNearDuplicate().getWindow().isNegative() || rules.getNearDuplicate().getWindow().isZero()) {
            throw new IllegalStateException("guardian.rules.near-duplicate.window must be positive");
        }
        if (rules.getNearDuplicate().getScanLimit() < 1) {
            throw new IllegalStateException("guardian.rules.near-duplicate.scan-limit must be >= 1");
        }
        double ratio = rules.getLowCacheReuse().getMinCacheRatio();
        if (ratio < 0 || ratio > 1) {
            throw new IllegalStateException("guardian.rules.low-cache-reuse.min-cache-ratio must be between 0 and 1");
        }
        if (rules.getLowCacheReuse().getMinPromptTokens() < 0) {
            throw new IllegalStateException("guardian.rules.low-cache-reuse.min-prompt-tokens must be >= 0");
        }
        ZoneId.of(properties.getDigest().getZone());
        CronExpression.parse(properties.getDigest().getDailyCron());
        CronExpression.parse(properties.getDigest().getWeeklyCron());
        requireNonNegative(properties.getPricing().getDefaultModel(), "default");
        properties.getPricing().getModels().forEach((name, price) -> requireNonNegative(price, name));
    }

    private static void requireNonNegative(GuardianProperties.ModelPrice price, String name) {
        if (isNegative(price.getInputPerMillion())
                || isNegative(price.getOutputPerMillion())
                || isNegative(price.getCachedInputPerMillion())) {
            throw new IllegalStateException("Model price '" + name + "' must be >= 0");
        }
    }

    private static boolean isNegative(BigDecimal value) {
        return value == null || value.signum() < 0;
    }
}
