package dev.hrutishaa.tokenspend.ingest;

import dev.hrutishaa.tokenspend.api.BadRequestException;
import dev.hrutishaa.tokenspend.api.NotFoundException;
import dev.hrutishaa.tokenspend.api.PageResponse;
import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import dev.hrutishaa.tokenspend.fingerprint.SimHashes;
import dev.hrutishaa.tokenspend.metrics.UsageMetrics;
import dev.hrutishaa.tokenspend.notify.AlertNotificationService;
import dev.hrutishaa.tokenspend.pricing.CostEstimator;
import dev.hrutishaa.tokenspend.repo.UsageEventRepository;
import dev.hrutishaa.tokenspend.repo.WasteAlertRepository;
import dev.hrutishaa.tokenspend.rules.RuleFinding;
import dev.hrutishaa.tokenspend.rules.WasteRuleEngine;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsageIngestService {

    private final UsageEventRepository events;
    private final WasteAlertRepository alerts;
    private final CostEstimator costEstimator;
    private final WasteRuleEngine rules;
    private final UsageMetrics metrics;
    private final AlertNotificationService notifications;
    private final Clock clock;

    public UsageIngestService(
            UsageEventRepository events,
            WasteAlertRepository alerts,
            CostEstimator costEstimator,
            WasteRuleEngine rules,
            UsageMetrics metrics,
            AlertNotificationService notifications,
            Clock clock) {
        this.events = events;
        this.alerts = alerts;
        this.costEstimator = costEstimator;
        this.rules = rules;
        this.metrics = metrics;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public IngestResult ingest(UsageEventRequest request) {
        int prompt = request.promptTokens();
        int completion = request.completionTokens();
        int cached = request.cachedPromptTokens() == null ? 0 : request.cachedPromptTokens();
        int system = request.systemPromptTokens() == null ? 0 : request.systemPromptTokens();
        if (cached > prompt) {
            throw new BadRequestException("cachedPromptTokens cannot exceed promptTokens");
        }
        if (system > prompt) {
            throw new BadRequestException("systemPromptTokens cannot exceed promptTokens");
        }
        String project = request.project().trim();
        String requestId = blankToNull(request.requestId());
        if (requestId != null) {
            var existing = events.findByProjectAndRequestId(project, requestId);
            if (existing.isPresent()) {
                UsageEvent prior = existing.get();
                return new IngestResult(prior, alerts.findByUsageEventIdOrderByCreatedAtAscIdAsc(prior.getId()), true);
            }
        }

        CostEstimator.PricedCost priced = costEstimator.estimate(request.model().trim(), prompt, completion, cached);
        Instant now = Instant.now(clock);
        UsageEvent event = new UsageEvent(
                UUID.randomUUID(),
                project,
                request.provider().trim(),
                request.model().trim(),
                prompt,
                completion,
                cached,
                system,
                blankToNull(request.promptHash()),
                SimHashes.parse(request.promptSimhash()),
                priced.amount(),
                priced.usedDefault(),
                request.occurredAt(),
                now,
                requestId);
        events.saveAndFlush(event);

        List<WasteAlert> created = new ArrayList<>();
        for (RuleFinding finding : rules.evaluate(event)) {
            WasteAlert alert = new WasteAlert(
                    UUID.randomUUID(),
                    finding.code(),
                    finding.severity(),
                    finding.message(),
                    event.getId(),
                    event.getProject(),
                    event.getModel(),
                    finding.estimatedWasteUsd(),
                    event.getOccurredAt(),
                    Instant.now(clock));
            created.add(alerts.save(alert));
        }
        alerts.flush();
        metrics.recordEvent(event);
        created.forEach(metrics::recordAlert);
        created.forEach(notifications::alertRaised);
        return new IngestResult(event, created, false);
    }

    @Transactional(readOnly = true)
    public UsageEventResponse get(UUID id) {
        UsageEvent event = events.findById(id).orElseThrow(() -> new NotFoundException("Usage event not found"));
        List<WasteAlert> eventAlerts = alerts.findByUsageEventIdOrderByCreatedAtAscIdAsc(id);
        return UsageEventResponse.from(event, null, eventAlerts);
    }

    @Transactional(readOnly = true)
    public PageResponse<UsageEventResponse> list(
            String project,
            String model,
            Instant from,
            Instant to,
            int page,
            int size) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new BadRequestException("from must be before to");
        }
        Page<UsageEvent> result = events.findAll(filter(project, model, from, to),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt")));
        if (result.getContent().isEmpty()) {
            return new PageResponse<>(List.of(), result.getNumber(), result.getSize(), result.getTotalElements());
        }
        Map<UUID, List<WasteAlert>> grouped = alerts.findByUsageEventIdIn(
                        result.getContent().stream().map(UsageEvent::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(WasteAlert::getUsageEventId));
        List<UsageEventResponse> items = result.getContent().stream()
                .map(event -> UsageEventResponse.from(event, null, grouped.getOrDefault(event.getId(), List.of())))
                .toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    private Specification<UsageEvent> filter(String project, String model, Instant from, Instant to) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (project != null && !project.isBlank()) {
                predicates.add(builder.equal(root.get("project"), project.trim()));
            }
            if (model != null && !model.isBlank()) {
                predicates.add(builder.equal(root.get("model"), model.trim()));
            }
            if (from != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("occurredAt"), from));
            }
            if (to != null) {
                predicates.add(builder.lessThan(root.get("occurredAt"), to));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
