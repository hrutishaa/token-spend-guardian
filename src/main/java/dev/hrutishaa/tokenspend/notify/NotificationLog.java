package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.domain.DeliveryStatus;
import dev.hrutishaa.tokenspend.domain.NotificationChannel;

public interface NotificationLog {

    void record(
            NotificationChannel channel,
            String destination,
            String subject,
            String body,
            DeliveryStatus status,
            String errorMessage);
}
