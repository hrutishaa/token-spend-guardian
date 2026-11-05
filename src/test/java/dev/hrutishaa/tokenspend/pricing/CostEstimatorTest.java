package dev.hrutishaa.tokenspend.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CostEstimatorTest {

    @Test
    void pricesUncachedCachedAndOutputTokens() {
        GuardianProperties properties = catalog();
        CostEstimator estimator = new CostEstimator(new ModelPriceCatalog(properties));

        CostEstimator.PricedCost cost = estimator.estimate("gpt-4o-mini", 1000, 500, 400);

        assertThat(cost.usedDefault()).isFalse();
        assertThat(cost.amount()).isEqualByComparingTo("0.00042000");
    }

    @Test
    void unknownModelUsesDefaultCatalog() {
        GuardianProperties properties = catalog();
        CostEstimator estimator = new CostEstimator(new ModelPriceCatalog(properties));

        CostEstimator.PricedCost cost = estimator.estimate("local-model", 1_000_000, 0, 0);

        assertThat(cost.usedDefault()).isTrue();
        assertThat(cost.amount()).isEqualByComparingTo("1.00000000");
    }

    @Test
    void lookupIsCaseInsensitive() {
        ModelPriceCatalog catalog = new ModelPriceCatalog(catalog());

        assertThat(catalog.resolve("GPT-4O-MINI").usedDefault()).isFalse();
    }

    private static GuardianProperties catalog() {
        GuardianProperties properties = new GuardianProperties();
        GuardianProperties.ModelPrice mini = new GuardianProperties.ModelPrice();
        mini.setInputPerMillion(new BigDecimal("0.15"));
        mini.setOutputPerMillion(new BigDecimal("0.60"));
        mini.setCachedInputPerMillion(new BigDecimal("0.075"));
        properties.getPricing().getModels().put("gpt-4o-mini", mini);
        return properties;
    }
}
