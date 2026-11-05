package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.repo.NotificationOutboxRepository;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationOutboxRepository repository;

    public NotificationController(NotificationOutboxRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<NotificationResponse> list(@RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
        return repository.findAll(PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }
}
