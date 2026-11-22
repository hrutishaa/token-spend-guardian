package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import dev.hrutishaa.tokenspend.digest.DigestResponse;
import dev.hrutishaa.tokenspend.domain.DeliveryStatus;
import dev.hrutishaa.tokenspend.domain.NotificationChannel;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Records the email that would be sent. No SMTP client and no mailbox credentials.
 */
@Component
@Order(2)
public class EmailAlertStub implements AlertChannel {

    private static final Logger log = LoggerFactory.getLogger(EmailAlertStub.class);

    private final GuardianProperties properties;
    private final NotificationLog notificationLog;

    public EmailAlertStub(GuardianProperties properties, NotificationLog notificationLog) {
        this.properties = properties;
        this.notificationLog = notificationLog;
    }

    @Override
    public void sendAlert(WasteAlert alert) {
        String to = recipient();
        if (to == null) {
            return;
        }
        String subject = "[token-spend-guardian] " + alert.getRuleCode() + " on " + alert.getProject();
        String body = """
                From: %s
                To: %s
                Rule: %s
                Severity: %s
                Project: %s
                Model: %s
                Waste USD: %s
                Usage event: %s
                Occurred at: %s

                %s
                """.formatted(
                sender(),
                to,
                alert.getRuleCode(),
                alert.getSeverity(),
                alert.getProject(),
                alert.getModel(),
                alert.getEstimatedWasteUsd().toPlainString(),
                alert.getUsageEventId(),
                alert.getOccurredAt(),
                alert.getMessage());
        notificationLog.record(NotificationChannel.EMAIL, to, subject, body, DeliveryStatus.RECORDED, null);
        log.info("Email stub recorded alert {} for {}", alert.getId(), to);
    }

    @Override
    public void sendDigest(DigestResponse digest) {
        String to = recipient();
        if (to == null) {
            return;
        }
        String subject = "[token-spend-guardian] " + digest.period() + " spend digest " + digest.periodStart();
        notificationLog.record(
                NotificationChannel.EMAIL,
                to,
                subject,
                DigestText.render(digest),
                DeliveryStatus.RECORDED,
                null);
        log.info("Email stub recorded digest {} {}", digest.period(), digest.periodStart());
    }

    private String recipient() {
        String to = properties.getAlerts().getEmailTo();
        if (to == null || to.isBlank()) {
            return null;
        }
        return to.trim();
    }

    private String sender() {
        String from = properties.getAlerts().getEmailFrom();
        if (from == null || from.isBlank()) {
            return "token-spend-guardian@localhost";
        }
        return from.trim();
    }
}
