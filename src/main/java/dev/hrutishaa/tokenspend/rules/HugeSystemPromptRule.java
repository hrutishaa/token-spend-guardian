package dev.hrutishaa.tokenspend.rules;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.Severity;
import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.pricing.CostEstimator;
import dev.hrutishaa.tokenspend.pricing.ModelPriceCatalog;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class HugeSystemPromptRule implements WasteRule {

    private final GuardianProperties properties;
    private final ModelPriceCatalog catalog;
    private final CostEstimator estimator;

    public HugeSystemPromptRule(GuardianProperties properties, ModelPriceCatalog catalog, CostEstimator estimator) {
        this.properties = properties;
        this.catalog = catalog;
        this.estimator = estimator;
    }

    @Override
    public List<RuleFinding> evaluate(UsageEvent event) {
        GuardianProperties.HugeSystemPrompt config = properties.getRules().getHugeSystemPrompt();
        if (!config.isEnabled()) {
            return List.of();
        }
        int max = config.getMaxSystemPromptTokens();
        int system = event.getSystemPromptTokens();
        if (system <= max) {
            return List.of();
        }
        int excess = system - max;
        int uncachedPrompt = Math.max(0, event.getPromptTokens() - event.getCachedPromptTokens());
        int excessUncached = Math.min(excess, uncachedPrompt);
        int excessCached = excess - excessUncached;
        BigDecimal waste = estimator.cost(
                catalog.resolve(event.getModel()).price(),
                excessUncached + excessCached,
                0,
                excessCached);
        Severity severity = system > max * 2L ? Severity.CRITICAL : Severity.WARN;
        String message = "System prompt is %d tokens, above the %d token budget (excess %d)."
                .formatted(system, max, excess);
        return List.of(new RuleFinding(RuleCode.HUGE_SYSTEM_PROMPT, severity, message, waste));
    }
}
