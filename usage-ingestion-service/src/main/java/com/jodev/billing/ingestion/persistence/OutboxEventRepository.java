package com.jodev.billing.ingestion.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, UUID> {

    List<OutboxEventEntity> findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();

    boolean existsByEventId(String eventId);

    @Query(
            value =
                    """
            SELECT COUNT(*) FROM outbox_event WHERE published_at IS NULL
            """,
            nativeQuery = true)
    long countUnpublished();

    @Query(
            value =
                    """
            SELECT * FROM outbox_event WHERE published_at IS NULL ORDER BY created_at ASC LIMIT :limit
            """,
            nativeQuery = true)
    List<OutboxEventEntity> fetchBatch(@Param("limit") int limit);
}
