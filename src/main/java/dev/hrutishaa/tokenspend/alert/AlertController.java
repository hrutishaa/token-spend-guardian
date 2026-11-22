package dev.hrutishaa.tokenspend.alert;

import dev.hrutishaa.tokenspend.api.PageResponse;
import dev.hrutishaa.tokenspend.domain.AlertStatus;
import dev.hrutishaa.tokenspend.domain.RuleCode;
import dev.hrutishaa.tokenspend.ingest.AlertResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.UUID;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService service;

    public AlertController(AlertService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<AlertResponse> list(
            @RequestParam(required = false) String project,
            @RequestParam(required = false) RuleCode rule,
            @RequestParam(required = false) AlertStatus status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {
        return service.list(project, rule, status, from, to, page, size);
    }

    @PostMapping("/{id}/acknowledge")
    public AlertResponse acknowledge(@PathVariable UUID id) {
        return service.acknowledge(id);
    }
}
