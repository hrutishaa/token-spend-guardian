package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import dev.hrutishaa.tokenspend.digest.DigestResponse;
import dev.hrutishaa.tokenspend.domain.DeliveryStatus;
import dev.hrutishaa.tokenspend.domain.NotificationChannel;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.Severity;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Component
@Order(1)
public class WebhookAlertChannel implements AlertChannel {

    private static final Logger log = LoggerFactory.getLogger(WebhookAlertChannel.class);

    private final String url;
    private final RestClient client;
    private final NotificationLog notificationLog;
    private final JsonMapper jsonMapper;

    public WebhookAlertChannel(
            GuardianProperties properties,
            RestClient.Builder builder,
            NotificationLog notificationLog,
            JsonMapper jsonMapper) {
        this.url = properties.getAlerts().getWebhookUrl() == null
                ? ""
                : properties.getAlerts().getWebhookUrl().trim();
        this.notificationLog = notificationLog;
        this.jsonMapper = jsonMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.client = builder.requestFactory(factory).build();
    }

    @Override
    public void sendAlert(WasteAlert alert) {
        if (url.isBlank()) {
            return;
        }
        AlertNotice notice = new AlertNotice(
                "waste_alert",
                alert.getId(),
                alert.getRuleCode(),
                alert.getSeverity(),
                alert.getProject(),
                alert.getModel(),
                alert.getMessage(),
                alert.getEstimatedWasteUsd(),
                alert.getUsageEventId(),
                alert.getOccurredAt());
        post("waste alert " + alert.getId(), notice);
    }

    @Override
    public void sendDigest(DigestResponse digest) {
        if (url.isBlank()) {
            return;
        }
        post("digest " + digest.period() + " " + digest.periodStart(), new DigestNotice("spend_digest", digest));
    }

    private void post(String subject, Object payload) {
        String destination = redact(url);
        try {
            String json = jsonMapper.writeValueAsString(payload);
            client.post()
                    .uri(URI.create(url))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json)
                    .retrieve()
                    .toBodilessEntity();
            notificationLog.record(NotificationChannel.WEBHOOK, destination, subject, json, DeliveryStatus.DELIVERED, null);
        } catch (RuntimeException exception) {
            log.warn("Webhook delivery failed for {}: {}", destination, exception.getMessage());
            notificationLog.record(
                    NotificationChannel.WEBHOOK,
                    destination,
                    subject,
                    "",
                    DeliveryStatus.FAILED,
                    exception.getMessage());
        }
    }

    static String redact(String raw) {
        try {
            URI uri = URI.create(raw);
            if (uri.getHost() == null) {
                return "(invalid-url)";
            }
            String path = uri.getPath() == null ? "" : uri.getPath();
            String scheme = uri.getScheme() == null ? "http" : uri.getScheme();
            int port = uri.getPort();
            String portText = port > 0 ? ":" + port : "";
            return scheme + "://" + uri.getHost() + portText + path;
        } catch (IllegalArgumentException exception) {
            return "(invalid-url)";
        }
    }

    public record AlertNotice(
            String type,
            UUID alertId,
            RuleCode rule,
            Severity severity,
            String project,
            String model,
            String message,
            BigDecimal estimatedWasteUsd,
            UUID usageEventId,
            Instant occurredAt) {
    }

    public record DigestNotice(String type, DigestResponse digest) {
    }
}
