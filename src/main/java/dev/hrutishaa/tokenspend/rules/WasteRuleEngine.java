package dev.hrutishaa.tokenspend.rules;

import dev.hrutishaa.tokenspend.domain.UsageEvent;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class WasteRuleEngine {

    private final List<WasteRule> rules;

    public WasteRuleEngine(List<WasteRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public List<RuleFinding> evaluate(UsageEvent event) {
        List<RuleFinding> findings = new ArrayList<>();
        for (WasteRule rule : rules) {
            findings.addAll(rule.evaluate(event));
        }
        return findings;
    }
}
