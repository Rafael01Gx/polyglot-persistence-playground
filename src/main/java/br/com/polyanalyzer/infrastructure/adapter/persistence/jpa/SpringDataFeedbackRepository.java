package br.com.polyanalyzer.infrastructure.adapter.persistence.jpa;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

@Repository
public interface SpringDataFeedbackRepository extends JpaRepository<FeedbackJpaEntity, UUID> {

    @Query("""
            SELECT COUNT(f)
            FROM FeedbackJpaEntity f
            WHERE (:startTime IS NULL OR f.processedAt >= :startTime)
            AND (:endTime IS NULL OR f.processedAt <= :endTime)
            """)
    long countAt(Instant startTime, Instant endTime);

    @Query("""
            SELECT c FROM FeedbackJpaEntity c
            WHERE c.processedAt IS NOT NULL
            AND (:startTime IS NULL OR c.processedAt >= :startTime)
            AND (:endTime IS NULL OR c.processedAt <= :endTime)
            ORDER BY c.processedAt DESC
            """)
    Stream<FeedbackJpaEntity> recentCompleteFeedbacks(
            PageRequest pageRequest,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);
}
