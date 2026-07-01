package br.com.polyanalyzer.infrastructure.adapter.persistence.jpa;

import br.com.polyanalyzer.domain.model.SentimentScore;
import br.com.polyanalyzer.domain.model.SentimentTrends;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpringDataFeedbackSentimentScoreRepository
                extends JpaRepository<FeedbackSentimentScoreJpaEntity, UUID> {

        List<FeedbackSentimentScoreJpaEntity> findByFeedbackId(UUID feedbackId);

        @Query("""
                        SELECT
                        f.sentiment,
                        ROUND(AVG(f.score), 2)
                        FROM FeedbackSentimentScoreJpaEntity f
                        WHERE (:startTime IS NULL OR f.processedAt >= :startTime)
                        AND (:endTime IS NULL OR f.processedAt <= :endTime)
                        GROUP BY f.sentiment
                        ORDER BY AVG(f.score) DESC
                        """)
        List<SentimentScore> sentimentDistribution(
                        @Param("startTime") Instant startTime,
                        @Param("endTime") Instant endTime);

        @Query("""
                        SELECT FUNCTION('DATE_FORMAT', f.processedAt, "%Y-%m-%dT%H:%iZ") as minute,
                                f.sentiment as sentiment,
                                ROUND(AVG(f.score),2) as avgPercentage
                                FROM FeedbackSentimentScoreJpaEntity f
                                WHERE (:startTime IS NULL OR f.processedAt >= :startTime)
                                AND (:endTime IS NULL OR f.processedAt <= :endTime)
                                GROUP BY minute, f.sentiment
                                ORDER BY minute ASC
                        """)
        List<Map<String, Object>> retrieveSentimentTrends(
                        @Param("startTime") Instant startTime,
                        @Param("endTime") Instant endTime);

        default List<SentimentTrends> sentimentTrends(Instant startTime, Instant endTime) {
                return retrieveSentimentTrends(startTime, endTime)
                                .stream()
                                .map(map -> new SentimentTrends(
                                                (String) map.get("minute"),
                                                (String) map.get("sentiment"),
                                                BigDecimal.valueOf((Double) map.get("avgPercentage"))
                                                                .setScale(2, RoundingMode.HALF_DOWN)))
                                .toList();
        }

        @Query("""
                        SELECT ROUND(AVG(f.score),2)
                        FROM FeedbackSentimentScoreJpaEntity f
                        WHERE (:startTime IS NULL OR f.processedAt >= :startTime)
                        AND (:endTime IS NULL OR f.processedAt <= :endTime)
                        """)
        Optional<BigDecimal> avgSentimentPercentage(
                        @Param("startTime") Instant startTime,
                        @Param("endTime") Instant endTime);

}
