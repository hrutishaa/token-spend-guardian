package dev.hrutishaa.tokenspend.rules;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.Severity;
import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.fingerprint.PromptSimHash;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class NearDuplicateRule implements WasteRule {

    private final GuardianProperties properties;
    private final RecentUsageLookup lookup;

    public NearDuplicateRule(GuardianProperties properties, RecentUsageLookup lookup) {
        this.properties = properties;
        this.lookup = lookup;
    }

    @Override
    public List<RuleFinding> evaluate(UsageEvent event) {
        GuardianProperties.NearDuplicate config = properties.getRules().getNearDuplicate();
        if (!config.isEnabled()) {
            return List.of();
        }
        if (event.getPromptHash() == null && event.getPromptSimhash() == null) {
            return List.of();
        }
        int neededPriors = Math.max(2, config.getMinOccurrences()) - 1;
        int maxDistance = Math.min(64, Math.max(0, config.getMaxHammingDistance()));
        List<UsageEvent> recent = lookup.findRecent(
                event.getProject(),
                event.getOccurredAt().minus(config.getWindow()),
                event.getOccurredAt(),
                event.getId(),
                Math.max(1, config.getScanLimit()));
        int matches = 0;
        int closest = Integer.MAX_VALUE;
        for (UsageEvent prior : recent) {
            Integer distance = distance(event, prior, maxDistance);
            if (distance == null) {
                continue;
            }
            matches++;
            closest = Math.min(closest, distance);
        }
        if (matches < neededPriors) {
            return List.of();
        }
        String closeness = closest == 0
                ? "exact fingerprint match"
                : "closest Hamming distance " + closest;
        String noun = matches == 1 ? "call" : "calls";
        String message = "Prompt matches %d earlier similar %s within %s (%s)."
                .formatted(matches, noun, config.getWindow(), closeness);
        return List.of(new RuleFinding(
                RuleCode.NEAR_DUPLICATE,
                Severity.WARN,
                message,
                event.getEstimatedCostUsd()));
    }

    private Integer distance(UsageEvent current, UsageEvent prior, int maxDistance) {
        if (current.getPromptHash() != null && current.getPromptHash().equals(prior.getPromptHash())) {
            return 0;
        }
        if (current.getPromptSimhash() == null || prior.getPromptSimhash() == null) {
            return null;
        }
        int distance = PromptSimHash.hammingDistance(current.getPromptSimhash(), prior.getPromptSimhash());
        return distance <= maxDistance ? distance : null;
    }
}
