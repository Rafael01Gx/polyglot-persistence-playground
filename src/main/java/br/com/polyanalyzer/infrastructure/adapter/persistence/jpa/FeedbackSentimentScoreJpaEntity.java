package br.com.polyanalyzer.infrastructure.adapter.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "feedbacks_sentiments_scores",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"feedback_id", "sentiment"})
        }
)
public class FeedbackSentimentScoreJpaEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "feedback_id", nullable = false)
    private FeedbackJpaEntity feedback;

    @Column(nullable = false, length = 64)
    private String sentiment;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal score;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected FeedbackSentimentScoreJpaEntity() {
    }

    public FeedbackSentimentScoreJpaEntity(UUID id,
                                           FeedbackJpaEntity feedback,
                                           String sentiment,
                                           BigDecimal score,
                                           Instant processedAt) {
        this.id = id;
        this.feedback = feedback;
        this.sentiment = sentiment;
        this.score = score;
        this.processedAt = processedAt;
    }

    public UUID getId() {
        return id;
    }

    public FeedbackJpaEntity getFeedback() {
        return feedback;
    }

    public String getSentiment() {
        return sentiment;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        FeedbackSentimentScoreJpaEntity that = (FeedbackSentimentScoreJpaEntity) o;
        return Objects.equals(sentiment, that.sentiment);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, sentiment);
    }
}
