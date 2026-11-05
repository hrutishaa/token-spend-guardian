package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.digest.DigestResponse;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AlertNotificationService {

    private static final Logger log = LoggerFactory.getLogger(AlertNotificationService.class);

    private final List<AlertChannel> channels;

    public AlertNotificationService(List<AlertChannel> channels) {
        this.channels = List.copyOf(channels);
    }

    public void alertRaised(WasteAlert alert) {
        for (AlertChannel channel : channels) {
            try {
                channel.sendAlert(alert);
            } catch (RuntimeException exception) {
                log.warn("Alert channel {} failed: {}", channel.getClass().getSimpleName(), exception.getMessage());
            }
        }
    }

    public void digestReady(DigestResponse digest) {
        for (AlertChannel channel : channels) {
            try {
                channel.sendDigest(digest);
            } catch (RuntimeException exception) {
                log.warn("Digest channel {} failed: {}", channel.getClass().getSimpleName(), exception.getMessage());
            }
        }
    }
}
