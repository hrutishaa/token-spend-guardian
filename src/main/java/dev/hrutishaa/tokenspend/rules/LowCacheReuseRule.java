package dev.hrutishaa.tokenspend.rules;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.Severity;
import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.pricing.ModelPriceCatalog;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class LowCacheReuseRule implements WasteRule {

    private static final BigDecimal MILLION = BigDecimal.valueOf(1_000_000L);

    private final GuardianProperties properties;
    private final ModelPriceCatalog catalog;

    public LowCacheReuseRule(GuardianProperties properties, ModelPriceCatalog catalog) {
        this.properties = properties;
        this.catalog = catalog;
    }

    @Override
    public List<RuleFinding> evaluate(UsageEvent event) {
        GuardianProperties.LowCacheReuse config = properties.getRules().getLowCacheReuse();
        if (!config.isEnabled()) {
            return List.of();
        }
        int prompt = event.getPromptTokens();
        if (prompt < config.getMinPromptTokens() || prompt == 0) {
            return List.of();
        }
        int cached = event.getCachedPromptTokens();
        double ratio = (double) cached / prompt;
        if (ratio + 1e-9 >= config.getMinCacheRatio()) {
            return List.of();
        }
        int target = (int) Math.ceil(prompt * config.getMinCacheRatio());
        int shortfall = Math.max(0, target - cached);
        GuardianProperties.ModelPrice price = catalog.resolve(event.getModel()).price();
        BigDecimal spread = price.getInputPerMillion().subtract(price.getCachedInputPerMillion());
        BigDecimal waste = BigDecimal.ZERO.setScale(8, RoundingMode.HALF_UP);
        if (shortfall > 0 && spread.signum() > 0) {
            waste = spread.multiply(BigDecimal.valueOf(shortfall))
                    .divide(MILLION, 8, RoundingMode.HALF_UP);
        }
        String message = "Cache reuse is %s of %d prompt tokens; expected at least %s for prompts this large."
                .formatted(
                        String.format(Locale.US, "%.1f%%", ratio * 100),
                        prompt,
                        String.format(Locale.US, "%.0f%%", config.getMinCacheRatio() * 100));
        return List.of(new RuleFinding(RuleCode.LOW_CACHE_REUSE, Severity.WARN, message, waste));
    }
}
