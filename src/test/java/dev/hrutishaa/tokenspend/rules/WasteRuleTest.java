package dev.hrutishaa.tokenspend.rules;

import static org.assertj.core.api.Assertions.assertThat;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.Severity;
import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.pricing.CostEstimator;
import dev.hrutishaa.tokenspend.pricing.ModelPriceCatalog;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WasteRuleTest {

    private final GuardianProperties properties = priced();
    private final ModelPriceCatalog catalog = new ModelPriceCatalog(properties);
    private final CostEstimator estimator = new CostEstimator(catalog);

    @Test
    void flagsSystemPromptsAboveTheBudget() {
        HugeSystemPromptRule rule = new HugeSystemPromptRule(properties, catalog, estimator);
        UsageEvent event = event(5000, 0, 0, 5000, "hash", 0L, new BigDecimal("0.00075000"));

        List<RuleFinding> findings = rule.evaluate(event);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).code()).isEqualTo(RuleCode.HUGE_SYSTEM_PROMPT);
        assertThat(findings.get(0).severity()).isEqualTo(Severity.CRITICAL);
        assertThat(findings.get(0).estimatedWasteUsd()).isEqualByComparingTo("0.00045000");
    }

    @Test
    void ignoresSystemPromptsInsideTheBudget() {
        HugeSystemPromptRule rule = new HugeSystemPromptRule(properties, catalog, estimator);

        assertThat(rule.evaluate(event(100, 10, 0, 80, null, null, BigDecimal.ZERO))).isEmpty();
    }

    @Test
    void flagsLowCacheReuseOnLargePrompts() {
        LowCacheReuseRule rule = new LowCacheReuseRule(properties, catalog);
        UsageEvent event = event(2000, 0, 100, 0, null, null, BigDecimal.ONE);

        List<RuleFinding> findings = rule.evaluate(event);

        assertThat(findings).singleElement().satisfies(finding -> {
            assertThat(finding.code()).isEqualTo(RuleCode.LOW_CACHE_REUSE);
            assertThat(finding.estimatedWasteUsd()).isEqualByComparingTo("0.00006750");
        });
    }

    @Test
    void matchesExactHashAndCloseSimhash() {
        UsageEvent first = event(100, 10, 0, 0, "same", 0L, new BigDecimal("0.00001000"));
        UsageEvent exact = event(100, 10, 0, 0, "same", 0b1111L, new BigDecimal("0.00002000"));
        UsageEvent near = event(100, 10, 0, 0, "other", 1L, new BigDecimal("0.00003000"));
        UsageEvent far = event(100, 10, 0, 0, "other", 0b1111L, new BigDecimal("0.00004000"));
        NearDuplicateRule rule = new NearDuplicateRule(properties, (project, from, to, excludeId, limit) -> List.of(first));

        assertThat(rule.evaluate(exact)).singleElement().satisfies(finding -> {
            assertThat(finding.code()).isEqualTo(RuleCode.NEAR_DUPLICATE);
            assertThat(finding.message()).contains("exact fingerprint match");
            assertThat(finding.estimatedWasteUsd()).isEqualByComparingTo("0.00002000");
        });
        assertThat(rule.evaluate(near)).singleElement()
                .extracting(RuleFinding::message)
                .asString()
                .contains("Hamming distance 1");
        assertThat(rule.evaluate(far)).isEmpty();
    }

    @Test
    void disabledRulesStayQuiet() {
        properties.getRules().getHugeSystemPrompt().setEnabled(false);
        properties.getRules().getLowCacheReuse().setEnabled(false);
        properties.getRules().getNearDuplicate().setEnabled(false);
        UsageEvent event = event(5000, 0, 0, 5000, "hash", 0L, BigDecimal.ONE);

        WasteRuleEngine engine = new WasteRuleEngine(List.of(
                new HugeSystemPromptRule(properties, catalog, estimator),
                new LowCacheReuseRule(properties, catalog),
                new NearDuplicateRule(properties, (project, from, to, excludeId, limit) -> List.of(event))));

        assertThat(engine.evaluate(event)).isEmpty();
    }

    private static UsageEvent event(
            int prompt,
            int completion,
            int cached,
            int system,
            String hash,
            Long simhash,
            BigDecimal cost) {
        return new UsageEvent(
                UUID.randomUUID(),
                "invoice-bot",
                "openai",
                "gpt-4o-mini",
                prompt,
                completion,
                cached,
                system,
                hash,
                simhash,
                cost,
                false,
                Instant.parse("2026-11-04T12:00:00Z"),
                Instant.parse("2026-11-04T12:00:01Z"),
                UUID.randomUUID().toString());
    }

    private static GuardianProperties priced() {
        GuardianProperties properties = new GuardianProperties();
        GuardianProperties.ModelPrice mini = new GuardianProperties.ModelPrice();
        mini.setInputPerMillion(new BigDecimal("0.15"));
        mini.setOutputPerMillion(new BigDecimal("0.60"));
        mini.setCachedInputPerMillion(new BigDecimal("0.075"));
        properties.getPricing().getModels().put("gpt-4o-mini", mini);
        return properties;
    }
}
