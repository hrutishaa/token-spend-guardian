package dev.hrutishaa.tokenspend.rules;

import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.Severity;
import java.math.BigDecimal;

public record RuleFinding(RuleCode code, Severity severity, String message, BigDecimal estimatedWasteUsd) {
}
