package dev.hrutishaa.tokenspend.ingest;

import dev.hrutishaa.tokenspend.api.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/v1/usage")
public class UsageController {

    private final UsageIngestService service;

    public UsageController(UsageIngestService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<UsageEventResponse> ingest(@Valid @RequestBody UsageEventRequest request) {
        IngestResult result = service.ingest(request);
        UsageEventResponse body = UsageEventResponse.from(result.event(), result.replay(), result.alerts());
        if (result.replay()) {
            return ResponseEntity.ok(body);
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/v1/usage/" + result.event().getId()))
                .body(body);
    }

    @GetMapping("/{id}")
    public UsageEventResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping
    public PageResponse<UsageEventResponse> list(
            @RequestParam(required = false) String project,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {
        return service.list(project, model, from, to, page, size);
    }
}
