package dev.hrutishaa.tokenspend.metrics;

import dev.hrutishaa.tokenspend.domain.DigestPeriod;
import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class UsageMetrics {

    private final MeterRegistry registry;

    public UsageMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordEvent(UsageEvent event) {
        registry.counter("guardian.usage.events", "model", event.getModel(), "provider", event.getProvider())
                .increment();
        registry.counter("guardian.usage.tokens", "model", event.getModel(), "kind", "prompt")
                .increment(event.getPromptTokens());
        registry.counter("guardian.usage.tokens", "model", event.getModel(), "kind", "completion")
                .increment(event.getCompletionTokens());
        registry.counter("guardian.usage.tokens", "model", event.getModel(), "kind", "cached")
                .increment(event.getCachedPromptTokens());
        registry.counter("guardian.usage.cost.usd", "model", event.getModel())
                .increment(event.getEstimatedCostUsd().doubleValue());
    }

    public void recordAlert(WasteAlert alert) {
        registry.counter("guardian.alerts", "rule", alert.getRuleCode().name(), "severity", alert.getSeverity().name())
                .increment();
    }

    public void recordDigest(DigestPeriod period) {
        registry.counter("guardian.digests", "period", period.name()).increment();
    }
}
