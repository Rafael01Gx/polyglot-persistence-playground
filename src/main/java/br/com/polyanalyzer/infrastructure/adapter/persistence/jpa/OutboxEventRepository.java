package br.com.polyanalyzer.infrastructure.adapter.persistence.jpa;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2")}) // SKIP_LOCKED
    @Query(value = """
            SELECT o
            FROM OutboxEvent o
            WHERE o.publishedAt IS NULL
            ORDER BY o.occurredAt ASC
            """)
    Slice<OutboxEvent> lockBatchForClaim(Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE OutboxEvent o SET 
              o.publishedAt = :processedAt
            WHERE o.id = :id
            """)
    void markAsPublished(@Param("id") UUID id,
                         @Param("processedAt") Instant processedAt);



}
