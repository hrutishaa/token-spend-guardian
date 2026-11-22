package dev.hrutishaa.tokenspend.pricing;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

@Component
public class CostEstimator {

    private static final BigDecimal MILLION = BigDecimal.valueOf(1_000_000L);

    private final ModelPriceCatalog catalog;

    public CostEstimator(ModelPriceCatalog catalog) {
        this.catalog = catalog;
    }

    public PricedCost estimate(String model, int promptTokens, int completionTokens, int cachedPromptTokens) {
        ResolvedPrice resolved = catalog.resolve(model);
        BigDecimal cost = cost(resolved.price(), promptTokens, completionTokens, cachedPromptTokens);
        return new PricedCost(cost, resolved.usedDefault());
    }

    public BigDecimal cost(GuardianProperties.ModelPrice price, int promptTokens, int completionTokens, int cachedPromptTokens) {
        int prompt = Math.max(promptTokens, 0);
        int cached = Math.min(Math.max(cachedPromptTokens, 0), prompt);
        int uncached = prompt - cached;
        int completion = Math.max(completionTokens, 0);
        BigDecimal amount = price.getInputPerMillion().multiply(BigDecimal.valueOf(uncached))
                .add(price.getCachedInputPerMillion().multiply(BigDecimal.valueOf(cached)))
                .add(price.getOutputPerMillion().multiply(BigDecimal.valueOf(completion)));
        return amount.divide(MILLION, 8, RoundingMode.HALF_UP);
    }

    public record PricedCost(BigDecimal amount, boolean usedDefault) {
    }
}
