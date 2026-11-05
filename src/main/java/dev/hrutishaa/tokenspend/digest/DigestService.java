package dev.hrutishaa.tokenspend.digest;

import dev.hrutishaa.tokenspend.api.PageResponse;
import dev.hrutishaa.tokenspend.domain.DigestPeriod;
import dev.hrutishaa.tokenspend.domain.SliceDimension;
import dev.hrutishaa.tokenspend.domain.SpendDigest;
import dev.hrutishaa.tokenspend.domain.SpendDigestSlice;
import dev.hrutishaa.tokenspend.metrics.UsageMetrics;
import dev.hrutishaa.tokenspend.notify.AlertNotificationService;
import dev.hrutishaa.tokenspend.repo.GroupTotal;
import dev.hrutishaa.tokenspend.repo.SpendDigestRepository;
import dev.hrutishaa.tokenspend.repo.SpendDigestSliceRepository;
import dev.hrutishaa.tokenspend.repo.UsageEventRepository;
import dev.hrutishaa.tokenspend.repo.WasteAlertRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DigestService {

    private final UsageEventRepository events;
    private final WasteAlertRepository alerts;
    private final SpendDigestRepository digests;
    private final SpendDigestSliceRepository slices;
    private final AlertNotificationService notifications;
    private final UsageMetrics metrics;
    private final EntityManager entityManager;
    private final Clock clock;
    private final ZoneId zone;

    public DigestService(
            UsageEventRepository events,
            WasteAlertRepository alerts,
            SpendDigestRepository digests,
            SpendDigestSliceRepository slices,
            AlertNotificationService notifications,
            UsageMetrics metrics,
            EntityManager entityManager,
            Clock clock) {
        this.events = events;
        this.alerts = alerts;
        this.digests = digests;
        this.slices = slices;
        this.notifications = notifications;
        this.metrics = metrics;
        this.entityManager = entityManager;
        this.clock = clock;
        this.zone = clock.getZone();
    }

    @Transactional(readOnly = true)
    public DigestResponse preview(DigestPeriod period, LocalDate day) {
        Computed computed = compute(period, day);
        return toResponse(computed, null, Instant.now(clock));
    }

    @Transactional
    public DigestResponse generateAndNotify(DigestPeriod period, LocalDate day) {
        Computed computed = compute(period, day);
        SpendDigest saved = persist(computed);
        DigestResponse response = toResponse(computed, saved.getId(), saved.getGeneratedAt());
        notifications.digestReady(response);
        metrics.recordDigest(period);
        return response;
    }

    @Transactional(readOnly = true)
    public PageResponse<DigestResponse> list(DigestPeriod period, int page, int size) {
        Page<SpendDigest> result = period == null
                ? digests.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "periodStart")))
                : digests.findAll(
                        (root, query, builder) -> builder.equal(root.get("period"), period),
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "periodStart")));
        List<DigestResponse> items = result.getContent().stream().map(this::fromStored).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    public LocalDate defaultDay(DigestPeriod period) {
        return LocalDate.now(clock);
    }

    private SpendDigest persist(Computed computed) {
        digests.findByPeriodAndPeriodStart(computed.period(), computed.periodStart()).ifPresent(existing -> {
            entityManager.createQuery("delete from SpendDigestSlice s where s.digestId = :id")
                    .setParameter("id", existing.getId())
                    .executeUpdate();
            digests.delete(existing);
            entityManager.flush();
        });
        Instant generatedAt = Instant.now(clock);
        SpendDigest digest = new SpendDigest(
                UUID.randomUUID(),
                computed.period(),
                computed.periodStart(),
                computed.rangeStart(),
                computed.rangeEnd(),
                computed.callCount(),
                computed.promptTokens(),
                computed.completionTokens(),
                computed.cachedPromptTokens(),
                computed.cost(),
                computed.waste(),
                computed.alertCount(),
                generatedAt);
        digests.saveAndFlush(digest);
        List<SpendDigestSlice> rows = new ArrayList<>();
        addSlices(rows, digest.getId(), SliceDimension.MODEL, computed.byModel());
        addSlices(rows, digest.getId(), SliceDimension.PROJECT, computed.byProject());
        addSlices(rows, digest.getId(), SliceDimension.RULE, computed.byRule());
        slices.saveAll(rows);
        return digest;
    }

    private DigestResponse fromStored(SpendDigest digest) {
        List<SpendDigestSlice> rows = slices.findByDigestId(digest.getId());
        return new DigestResponse(
                digest.getId(),
                digest.getPeriod(),
                digest.getPeriodStart(),
                digest.getRangeStart(),
                digest.getRangeEnd(),
                digest.getCallCount(),
                digest.getPromptTokens(),
                digest.getCompletionTokens(),
                digest.getCachedPromptTokens(),
                digest.getEstimatedCostUsd(),
                digest.getEstimatedWasteUsd(),
                digest.getAlertCount(),
                mapSlices(rows, SliceDimension.MODEL),
                mapSlices(rows, SliceDimension.PROJECT),
                mapSlices(rows, SliceDimension.RULE),
                digest.getGeneratedAt());
    }

    private Computed compute(DigestPeriod period, LocalDate day) {
        LocalDate periodStart = periodStart(period, day);
        Instant from = periodStart.atStartOfDay(zone).toInstant();
        Instant to = switch (period) {
            case DAILY -> periodStart.plusDays(1).atStartOfDay(zone).toInstant();
            case WEEKLY -> periodStart.plusWeeks(1).atStartOfDay(zone).toInstant();
        };
        Tuple totals = events.summarize(from, to);
        long calls = asLong(totals.get(0));
        long prompt = asLong(totals.get(1));
        long completion = asLong(totals.get(2));
        long cached = asLong(totals.get(3));
        BigDecimal cost = asMoney(totals.get(4));
        BigDecimal waste = asMoney(alerts.sumWasteForEvents(from, to));
        long alertCount = alerts.countForEvents(from, to);
        List<SliceResponse> byModel = merge(events.costByModel(from, to), alerts.wasteByModel(from, to));
        List<SliceResponse> byProject = merge(events.costByProject(from, to), alerts.wasteByProject(from, to));
        List<SliceResponse> byRule = alerts.wasteByRule(from, to).stream()
                .map(row -> new SliceResponse(row.getSliceKey().name(), row.getCallCount(), money(0), asMoney(row.getTotal())))
                .sorted(Comparator.comparing(SliceResponse::estimatedWasteUsd).reversed())
                .toList();
        return new Computed(period, periodStart, from, to, calls, prompt, completion, cached, cost, waste, alertCount,
                byModel, byProject, byRule);
    }

    private List<SliceResponse> merge(List<GroupTotal> costs, List<GroupTotal> wastes) {
        Map<String, SliceResponse> merged = new LinkedHashMap<>();
        for (GroupTotal cost : costs) {
            merged.put(cost.getSliceKey(), new SliceResponse(cost.getSliceKey(), cost.getCallCount(), asMoney(cost.getTotal()), money(0)));
        }
        for (GroupTotal waste : wastes) {
            merged.merge(
                    waste.getSliceKey(),
                    new SliceResponse(waste.getSliceKey(), 0, money(0), asMoney(waste.getTotal())),
                    (left, right) -> new SliceResponse(
                            left.key(),
                            left.callCount(),
                            left.estimatedCostUsd(),
                            right.estimatedWasteUsd()));
        }
        return merged.values().stream()
                .sorted(Comparator.comparing(SliceResponse::estimatedCostUsd).reversed()
                        .thenComparing(SliceResponse::key))
                .toList();
    }

    private static void addSlices(List<SpendDigestSlice> rows, UUID digestId, SliceDimension dimension, List<SliceResponse> slices) {
        for (SliceResponse slice : slices) {
            rows.add(new SpendDigestSlice(
                    UUID.randomUUID(),
                    digestId,
                    dimension,
                    slice.key(),
                    slice.callCount(),
                    slice.estimatedCostUsd(),
                    slice.estimatedWasteUsd()));
        }
    }

    private static List<SliceResponse> mapSlices(List<SpendDigestSlice> rows, SliceDimension dimension) {
        return rows.stream()
                .filter(row -> row.getDimension() == dimension)
                .map(row -> new SliceResponse(row.getSliceKey(), row.getCallCount(), row.getEstimatedCostUsd(), row.getEstimatedWasteUsd()))
                .toList();
    }

    private static DigestResponse toResponse(Computed computed, UUID id, Instant generatedAt) {
        return new DigestResponse(
                id,
                computed.period(),
                computed.periodStart(),
                computed.rangeStart(),
                computed.rangeEnd(),
                computed.callCount(),
                computed.promptTokens(),
                computed.completionTokens(),
                computed.cachedPromptTokens(),
                computed.cost(),
                computed.waste(),
                computed.alertCount(),
                computed.byModel(),
                computed.byProject(),
                computed.byRule(),
                generatedAt);
    }

    static LocalDate periodStart(DigestPeriod period, LocalDate day) {
        if (period == DigestPeriod.DAILY) {
            return day;
        }
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private static long asLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalStateException("Expected a number but was " + value.getClass().getName());
    }

    private static BigDecimal asMoney(Object value) {
        if (value == null) {
            return money(0);
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.setScale(8, RoundingMode.HALF_UP);
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue()).setScale(8, RoundingMode.HALF_UP);
        }
        throw new IllegalStateException("Expected a number but was " + value.getClass().getName());
    }

    private static BigDecimal money(long value) {
        return BigDecimal.valueOf(value).setScale(8, RoundingMode.HALF_UP);
    }

    private record Computed(
            DigestPeriod period,
            LocalDate periodStart,
            Instant rangeStart,
            Instant rangeEnd,
            long callCount,
            long promptTokens,
            long completionTokens,
            long cachedPromptTokens,
            BigDecimal cost,
            BigDecimal waste,
            long alertCount,
            List<SliceResponse> byModel,
            List<SliceResponse> byProject,
            List<SliceResponse> byRule) {
    }
}
