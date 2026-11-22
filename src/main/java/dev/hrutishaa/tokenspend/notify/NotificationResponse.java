package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.domain.DeliveryStatus;
import dev.hrutishaa.tokenspend.domain.NotificationChannel;
import dev.hrutishaa.tokenspend.domain.NotificationOutboxEntry;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationChannel channel,
        String destination,
        String subject,
        String body,
        DeliveryStatus status,
        String errorMessage,
        Instant createdAt) {

    public static NotificationResponse from(NotificationOutboxEntry entry) {
        return new NotificationResponse(
                entry.getId(),
                entry.getChannel(),
                entry.getDestination(),
                entry.getSubject(),
                entry.getBody(),
                entry.getStatus(),
                entry.getErrorMessage(),
                entry.getCreatedAt());
    }
}
