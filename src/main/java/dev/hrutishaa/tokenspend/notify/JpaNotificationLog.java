package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.domain.DeliveryStatus;
import dev.hrutishaa.tokenspend.domain.NotificationChannel;
import dev.hrutishaa.tokenspend.domain.NotificationOutboxEntry;
import dev.hrutishaa.tokenspend.repo.NotificationOutboxRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaNotificationLog implements NotificationLog {

    private final NotificationOutboxRepository repository;
    private final Clock clock;

    public JpaNotificationLog(NotificationOutboxRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void record(
            NotificationChannel channel,
            String destination,
            String subject,
            String body,
            DeliveryStatus status,
            String errorMessage) {
        repository.save(new NotificationOutboxEntry(
                UUID.randomUUID(),
                channel,
                clip(destination, 500),
                clip(subject, 200),
                clip(body, 8000),
                status,
                errorMessage == null ? null : clip(errorMessage, 1000),
                Instant.now(clock)));
    }

    static String clip(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
