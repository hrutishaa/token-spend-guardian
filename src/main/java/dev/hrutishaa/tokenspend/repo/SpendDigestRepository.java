package dev.hrutishaa.tokenspend.repo;

import dev.hrutishaa.tokenspend.domain.DigestPeriod;
import dev.hrutishaa.tokenspend.domain.SpendDigest;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpendDigestRepository extends JpaRepository<SpendDigest, UUID>, JpaSpecificationExecutor<SpendDigest> {

    Optional<SpendDigest> findByPeriodAndPeriodStart(DigestPeriod period, LocalDate periodStart);
}
