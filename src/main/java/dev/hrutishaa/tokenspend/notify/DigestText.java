package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.digest.DigestResponse;
import dev.hrutishaa.tokenspend.digest.SliceResponse;
import java.util.stream.Collectors;

public final class DigestText {

    private DigestText() {
    }

    public static String render(DigestResponse digest) {
        String models = digest.byModel().stream().map(DigestText::line).collect(Collectors.joining("\n"));
        String projects = digest.byProject().stream().map(DigestText::line).collect(Collectors.joining("\n"));
        String rules = digest.byRule().stream().map(DigestText::line).collect(Collectors.joining("\n"));
        return """
                Period: %s %s
                Range: %s to %s
                Calls: %d
                Prompt tokens: %d
                Completion tokens: %d
                Cached prompt tokens: %d
                Estimated cost USD: %s
                Estimated waste USD: %s
                Alerts: %d

                By model:
                %s

                By project:
                %s

                By rule:
                %s
                """.formatted(
                digest.period(),
                digest.periodStart(),
                digest.rangeStart(),
                digest.rangeEnd(),
                digest.callCount(),
                digest.promptTokens(),
                digest.completionTokens(),
                digest.cachedPromptTokens(),
                digest.estimatedCostUsd().toPlainString(),
                digest.estimatedWasteUsd().toPlainString(),
                digest.alertCount(),
                models.isBlank() ? "(none)" : models,
                projects.isBlank() ? "(none)" : projects,
                rules.isBlank() ? "(none)" : rules);
    }

    private static String line(SliceResponse slice) {
        return "- %s calls=%d cost=%s waste=%s".formatted(
                slice.key(),
                slice.callCount(),
                slice.estimatedCostUsd().toPlainString(),
                slice.estimatedWasteUsd().toPlainString());
    }
}
