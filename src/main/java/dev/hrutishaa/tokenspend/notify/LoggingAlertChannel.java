package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.digest.DigestResponse;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class LoggingAlertChannel implements AlertChannel {

    private static final Logger log = LoggerFactory.getLogger(LoggingAlertChannel.class);

    @Override
    public void sendAlert(WasteAlert alert) {
        log.info(
                "Waste alert {} rule={} severity={} project={} model={} wasteUsd={}",
                alert.getId(),
                alert.getRuleCode(),
                alert.getSeverity(),
                alert.getProject(),
                alert.getModel(),
                alert.getEstimatedWasteUsd());
    }

    @Override
    public void sendDigest(DigestResponse digest) {
        log.info(
                "Spend digest {} {} calls={} costUsd={} wasteUsd={} alerts={}",
                digest.period(),
                digest.periodStart(),
                digest.callCount(),
                digest.estimatedCostUsd(),
                digest.estimatedWasteUsd(),
                digest.alertCount());
    }
}
