package dev.hrutishaa.tokenspend.digest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import dev.hrutishaa.tokenspend.domain.DigestPeriod;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DigestSchedulerTest {

    @Test
    void scheduledJobsCoverThePreviousCompletedPeriod() {
        DigestService digests = mock(DigestService.class);
        Clock clock = Clock.fixed(Instant.parse("2026-11-05T10:15:30Z"), ZoneOffset.UTC);
        DigestScheduler scheduler = new DigestScheduler(digests, clock);

        scheduler.runDaily();
        scheduler.runWeekly();

        verify(digests).generateAndNotify(DigestPeriod.DAILY, LocalDate.parse("2026-11-04"));
        verify(digests).generateAndNotify(DigestPeriod.WEEKLY, LocalDate.parse("2026-10-26"));
    }

    @Test
    void weeklyPeriodStartsOnMonday() {
        assertThat(DigestService.periodStart(DigestPeriod.WEEKLY, LocalDate.parse("2026-11-05")))
                .isEqualTo(LocalDate.parse("2026-11-02"));
    }
}
