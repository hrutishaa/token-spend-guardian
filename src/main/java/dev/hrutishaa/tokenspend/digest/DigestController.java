package dev.hrutishaa.tokenspend.digest;

import dev.hrutishaa.tokenspend.api.PageResponse;
import dev.hrutishaa.tokenspend.domain.DigestPeriod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/v1/digests")
public class DigestController {

    private final DigestService service;

    public DigestController(DigestService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<DigestResponse> list(
            @RequestParam(required = false) DigestPeriod period,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(period, page, size);
    }

    @GetMapping("/daily")
    public DigestResponse daily(@RequestParam(required = false) LocalDate date) {
        LocalDate day = date == null ? service.defaultDay(DigestPeriod.DAILY) : date;
        return service.preview(DigestPeriod.DAILY, day);
    }

    @GetMapping("/weekly")
    public DigestResponse weekly(@RequestParam(required = false) LocalDate weekOf) {
        LocalDate day = weekOf == null ? service.defaultDay(DigestPeriod.WEEKLY) : weekOf;
        return service.preview(DigestPeriod.WEEKLY, day);
    }

    @PostMapping("/daily")
    public DigestResponse generateDaily(@RequestParam(required = false) LocalDate date) {
        LocalDate day = date == null ? service.defaultDay(DigestPeriod.DAILY) : date;
        return service.generateAndNotify(DigestPeriod.DAILY, day);
    }

    @PostMapping("/weekly")
    public DigestResponse generateWeekly(@RequestParam(required = false) LocalDate weekOf) {
        LocalDate day = weekOf == null ? service.defaultDay(DigestPeriod.WEEKLY) : weekOf;
        return service.generateAndNotify(DigestPeriod.WEEKLY, day);
    }
}
