package dev.hrutishaa.tokenspend.repo;

import dev.hrutishaa.tokenspend.domain.UsageEvent;
import jakarta.persistence.Tuple;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsageEventRepository extends JpaRepository<UsageEvent, UUID>, JpaSpecificationExecutor<UsageEvent> {

    Optional<UsageEvent> findByProjectAndRequestId(String project, String requestId);

    @Query("""
            select e from UsageEvent e
            where e.project = :project
              and e.occurredAt >= :from
              and e.occurredAt <= :to
              and e.id <> :excludeId
            order by e.occurredAt desc
            """)
    List<UsageEvent> findRecent(
            @Param("project") String project,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("excludeId") UUID excludeId,
            Pageable pageable);

    @Query("""
            select count(e),
                   sum(e.promptTokens),
                   sum(e.completionTokens),
                   sum(e.cachedPromptTokens),
                   sum(e.estimatedCostUsd)
            from UsageEvent e
            where e.occurredAt >= :from and e.occurredAt < :to
            """)
    Tuple summarize(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select e.model as sliceKey, count(e) as callCount, sum(e.estimatedCostUsd) as total
            from UsageEvent e
            where e.occurredAt >= :from and e.occurredAt < :to
            group by e.model
            """)
    List<GroupTotal> costByModel(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select e.project as sliceKey, count(e) as callCount, sum(e.estimatedCostUsd) as total
            from UsageEvent e
            where e.occurredAt >= :from and e.occurredAt < :to
            group by e.project
            """)
    List<GroupTotal> costByProject(@Param("from") Instant from, @Param("to") Instant to);
}
