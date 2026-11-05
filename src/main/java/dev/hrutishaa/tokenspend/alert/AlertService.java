package dev.hrutishaa.tokenspend.alert;

import dev.hrutishaa.tokenspend.api.BadRequestException;
import dev.hrutishaa.tokenspend.api.NotFoundException;
import dev.hrutishaa.tokenspend.api.PageResponse;
import dev.hrutishaa.tokenspend.domain.AlertStatus;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.domain.WasteAlert;
import dev.hrutishaa.tokenspend.ingest.AlertResponse;
import dev.hrutishaa.tokenspend.repo.WasteAlertRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertService {

    private final WasteAlertRepository alerts;
    private final Clock clock;

    public AlertService(WasteAlertRepository alerts, Clock clock) {
        this.alerts = alerts;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<AlertResponse> list(
            String project,
            RuleCode rule,
            AlertStatus status,
            Instant from,
            Instant to,
            int page,
            int size) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new BadRequestException("from must be before to");
        }
        Page<WasteAlert> result = alerts.findAll(filter(project, rule, status, from, to),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt")));
        List<AlertResponse> items = result.getContent().stream().map(AlertResponse::from).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional
    public AlertResponse acknowledge(UUID id) {
        WasteAlert alert = alerts.findById(id).orElseThrow(() -> new NotFoundException("Alert not found"));
        alert.acknowledge(Instant.now(clock));
        return AlertResponse.from(alert);
    }

    private Specification<WasteAlert> filter(
            String project,
            RuleCode rule,
            AlertStatus status,
            Instant from,
            Instant to) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (project != null && !project.isBlank()) {
                predicates.add(builder.equal(root.get("project"), project.trim()));
            }
            if (rule != null) {
                predicates.add(builder.equal(root.get("ruleCode"), rule));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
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
}
