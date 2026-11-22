package dev.hrutishaa.tokenspend.repo;

import dev.hrutishaa.tokenspend.domain.NotificationOutboxEntry;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutboxEntry, UUID> {
}
