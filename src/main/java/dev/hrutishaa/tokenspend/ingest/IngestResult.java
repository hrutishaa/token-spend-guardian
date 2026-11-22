package dev.hrutishaa.tokenspend.ingest;

import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import java.util.List;

public record IngestResult(UsageEvent event, List<WasteAlert> alerts, boolean replay) {

    public IngestResult {
        alerts = alerts == null ? List.of() : List.copyOf(alerts);
    }
}
