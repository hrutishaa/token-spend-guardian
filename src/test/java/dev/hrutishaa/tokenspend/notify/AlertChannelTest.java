package dev.hrutishaa.tokenspend.notify;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import dev.hrutishaa.tokenspend.config.GuardianProperties;
import dev.hrutishaa.tokenspend.domain.DeliveryStatus;
import dev.hrutishaa.tokenspend.domain.NotificationChannel;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.Severity;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class AlertChannelTest {

    @Test
    void webhookPostsJsonAndDropsQuerySecrets() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/hook", exchange -> {
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            int port = server.getAddress().getPort();
            GuardianProperties properties = new GuardianProperties();
            properties.getAlerts().setWebhookUrl("http://127.0.0.1:" + port + "/hook?token=secret");
            RecordingLog log = new RecordingLog();
            WebhookAlertChannel channel = new WebhookAlertChannel(
                    properties,
                    RestClient.builder(),
                    log,
                    JsonMapper.builder().build());

            channel.sendAlert(alert());

            assertThat(body.get()).contains("HUGE_SYSTEM_PROMPT");
            assertThat(log.entries).singleElement().satisfies(entry -> {
                assertThat(entry.channel()).isEqualTo(NotificationChannel.WEBHOOK);
                assertThat(entry.status()).isEqualTo(DeliveryStatus.DELIVERED);
                assertThat(entry.destination()).isEqualTo("http://127.0.0.1:" + port + "/hook");
                assertThat(entry.destination()).doesNotContain("secret");
            });
        } finally {
            server.stop(0);
        }
    }

    @Test
    void webhookFailureIsRecordedAndDoesNotThrow() {
        GuardianProperties properties = new GuardianProperties();
        properties.getAlerts().setWebhookUrl("http://127.0.0.1:1/hook");
        RecordingLog log = new RecordingLog();
        WebhookAlertChannel channel = new WebhookAlertChannel(
                properties,
                RestClient.builder(),
                log,
                JsonMapper.builder().build());

        channel.sendAlert(alert());

        assertThat(log.entries).singleElement().extracting(LogEntry::status).isEqualTo(DeliveryStatus.FAILED);
    }

    @Test
    void blankWebhookDoesNothing() {
        RecordingLog log = new RecordingLog();
        WebhookAlertChannel channel = new WebhookAlertChannel(
                new GuardianProperties(),
                RestClient.builder(),
                log,
                JsonMapper.builder().build());

        channel.sendAlert(alert());

        assertThat(log.entries).isEmpty();
    }

    @Test
    void emailStubRecordsWithoutSending() {
        GuardianProperties properties = new GuardianProperties();
        properties.getAlerts().setEmailTo("ops@example.com");
        RecordingLog log = new RecordingLog();
        EmailAlertStub stub = new EmailAlertStub(properties, log);

        stub.sendAlert(alert());

        assertThat(log.entries).singleElement().satisfies(entry -> {
            assertThat(entry.channel()).isEqualTo(NotificationChannel.EMAIL);
            assertThat(entry.status()).isEqualTo(DeliveryStatus.RECORDED);
            assertThat(entry.destination()).isEqualTo("ops@example.com");
            assertThat(entry.body()).contains("From: token-spend-guardian@localhost");
            assertThat(entry.body()).contains("System prompt is 5000 tokens");
        });
    }

    private static WasteAlert alert() {
        return new WasteAlert(
                UUID.randomUUID(),
                RuleCode.HUGE_SYSTEM_PROMPT,
                Severity.CRITICAL,
                "System prompt is 5000 tokens, above the 2000 token budget (excess 3000).",
                UUID.randomUUID(),
                "invoice-bot",
                "gpt-4o-mini",
                new BigDecimal("0.00045000"),
                Instant.parse("2026-11-04T12:00:00Z"),
                Instant.parse("2026-11-04T12:00:01Z"));
    }

    private record LogEntry(
            NotificationChannel channel,
            String destination,
            String subject,
            String body,
            DeliveryStatus status,
            String error) {
    }

    private static final class RecordingLog implements NotificationLog {
        private final List<LogEntry> entries = new ArrayList<>();

        @Override
        public void record(
                NotificationChannel channel,
                String destination,
                String subject,
                String body,
                DeliveryStatus status,
                String errorMessage) {
            entries.add(new LogEntry(channel, destination, subject, body, status, errorMessage));
        }
    }
}
