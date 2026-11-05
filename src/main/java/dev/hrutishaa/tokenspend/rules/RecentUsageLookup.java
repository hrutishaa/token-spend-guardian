package dev.hrutishaa.tokenspend.rules;

import dev.hrutishaa.tokenspend.domain.UsageEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface RecentUsageLookup {

    List<UsageEvent> findRecent(String project, Instant from, Instant to, UUID excludeId, int limit);
}
