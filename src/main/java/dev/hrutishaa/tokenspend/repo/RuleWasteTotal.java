package dev.hrutishaa.tokenspend.repo;

import dev.hrutishaa.tokenspend.domain.RuleCode;
import java.math.BigDecimal;

public interface RuleWasteTotal {

    RuleCode getSliceKey();

    long getCallCount();

    BigDecimal getTotal();
}
