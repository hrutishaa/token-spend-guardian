package dev.hrutishaa.tokenspend.rules;

import dev.hrutishaa.tokenspend.domain.UsageEvent;
import dev.hrutishaa.tokenspend.repo.UsageEventRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
public class RepositoryRecentUsageLookup implements RecentUsageLookup {

    private final UsageEventRepository events;

    public RepositoryRecentUsageLookup(UsageEventRepository events) {
        this.events = events;
    }

    @Override
    public List<UsageEvent> findRecent(String project, Instant from, Instant to, UUID excludeId, int limit) {
        return events.findRecent(project, from, to, excludeId, PageRequest.of(0, limit));
    }
}
