package dev.hrutishaa.tokenspend.rules;

import dev.hrutishaa.tokenspend.domain.UsageEvent;
import java.util.List;

public interface WasteRule {

    List<RuleFinding> evaluate(UsageEvent event);
}
