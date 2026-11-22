package dev.hrutishaa.tokenspend.repo;

import dev.hrutishaa.tokenspend.domain.WasteAlert;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WasteAlertRepository extends JpaRepository<WasteAlert, UUID>, JpaSpecificationExecutor<WasteAlert> {

    List<WasteAlert> findByUsageEventIdIn(Collection<UUID> usageEventIds);

    List<WasteAlert> findByUsageEventIdOrderByCreatedAtAscIdAsc(UUID usageEventId);

    @Query("""
            select count(a)
            from WasteAlert a, UsageEvent e
            where a.usageEventId = e.id
              and e.occurredAt >= :from
              and e.occurredAt < :to
            """)
    long countForEvents(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select sum(a.estimatedWasteUsd)
            from WasteAlert a, UsageEvent e
            where a.usageEventId = e.id
              and e.occurredAt >= :from
              and e.occurredAt < :to
            """)
    BigDecimal sumWasteForEvents(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select e.model as sliceKey, count(a) as callCount, sum(a.estimatedWasteUsd) as total
            from WasteAlert a, UsageEvent e
            where a.usageEventId = e.id
              and e.occurredAt >= :from
              and e.occurredAt < :to
            group by e.model
            """)
    List<GroupTotal> wasteByModel(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select e.project as sliceKey, count(a) as callCount, sum(a.estimatedWasteUsd) as total
            from WasteAlert a, UsageEvent e
            where a.usageEventId = e.id
              and e.occurredAt >= :from
              and e.occurredAt < :to
            group by e.project
            """)
    List<GroupTotal> wasteByProject(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select a.ruleCode as sliceKey, count(a) as callCount, sum(a.estimatedWasteUsd) as total
            from WasteAlert a, UsageEvent e
            where a.usageEventId = e.id
              and e.occurredAt >= :from
              and e.occurredAt < :to
            group by a.ruleCode
            """)
    List<RuleWasteTotal> wasteByRule(@Param("from") Instant from, @Param("to") Instant to);
}
