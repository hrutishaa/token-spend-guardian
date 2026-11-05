package dev.hrutishaa.tokenspend.repo;

import dev.hrutishaa.tokenspend.domain.SpendDigestSlice;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpendDigestSliceRepository extends JpaRepository<SpendDigestSlice, UUID> {

    List<SpendDigestSlice> findByDigestId(UUID digestId);
}
