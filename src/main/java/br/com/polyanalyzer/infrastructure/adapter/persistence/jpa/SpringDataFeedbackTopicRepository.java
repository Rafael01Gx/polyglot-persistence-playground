package br.com.polyanalyzer.infrastructure.adapter.persistence.jpa;

import br.com.polyanalyzer.domain.model.TopicCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface SpringDataFeedbackTopicRepository extends JpaRepository<FeedbackTopicJpaEntity, UUID> {

        @Query("""
                        SELECT COUNT(DISTINCT ft.topic) FROM FeedbackTopicJpaEntity ft
                        WHERE (:startTime IS NULL OR ft.processedAt >= :startTime)
                        AND (:endTime IS NULL OR ft.processedAt <= :endTime)
                        """)
        long distinctTopicCount(
                        @Param("startTime") Instant startTime,
                        @Param("endTime") Instant endTime);

        @Query("""
                        SELECT ft.topic, COUNT(ft.topic)
                        FROM FeedbackTopicJpaEntity ft
                        WHERE (:startTime IS NULL OR ft.processedAt >= :startTime)
                        AND (:endTime IS NULL OR ft.processedAt <= :endTime)
                        GROUP BY ft.topic
                        ORDER BY COUNT(ft.topic) desc
                        """)
        List<TopicCount> contAllByDistinctTopic(
                        @Param("startTime") Instant startTime,
                        @Param("endTime") Instant endTime);

        List<FeedbackTopicJpaEntity> findAllByFeedbackId(UUID id);

}
