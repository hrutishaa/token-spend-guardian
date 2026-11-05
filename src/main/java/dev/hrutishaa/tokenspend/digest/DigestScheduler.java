package dev.hrutishaa.tokenspend.digest;

import dev.hrutishaa.tokenspend.domain.DigestPeriod;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "guardian.digest.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class DigestScheduler {

    private final DigestService digests;
    private final Clock clock;

    public DigestScheduler(DigestService digests, Clock clock) {
        this.digests = digests;
        this.clock = clock;
    }

    @Scheduled(cron = "${guardian.digest.daily-cron}", zone = "${guardian.digest.zone}")
    public void runDaily() {
        digests.generateAndNotify(DigestPeriod.DAILY, LocalDate.now(clock).minusDays(1));
    }

    @Scheduled(cron = "${guardian.digest.weekly-cron}", zone = "${guardian.digest.zone}")
    public void runWeekly() {
        LocalDate thisWeek = LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        digests.generateAndNotify(DigestPeriod.WEEKLY, thisWeek.minusWeeks(1));
    }
}
