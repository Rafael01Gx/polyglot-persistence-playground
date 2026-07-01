package br.com.polyanalyzer.infrastructure.adapter.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "feedbacks_topics",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"feedback_id", "topic"})
        })
public class FeedbackTopicJpaEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "feedback_id", nullable = false)
    private FeedbackJpaEntity feedback;

    @Column(nullable = false, length = 64)
    private String topic;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected FeedbackTopicJpaEntity() {
    }

    public FeedbackTopicJpaEntity(UUID id, FeedbackJpaEntity feedback, String topic, Instant processedAt) {
        this.id = id;
        this.feedback = feedback;
        this.topic = topic;
        this.processedAt = processedAt;
    }

    public UUID getId() {
        return id;
    }

    public FeedbackJpaEntity getFeedback() {
        return feedback;
    }

    public String getTopic() {
        return topic;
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
        FeedbackTopicJpaEntity that = (FeedbackTopicJpaEntity) o;
        return Objects.equals(topic, that.topic);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, topic);
    }
}
