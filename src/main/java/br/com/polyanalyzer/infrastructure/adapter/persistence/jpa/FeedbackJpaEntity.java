package br.com.polyanalyzer.infrastructure.adapter.persistence.jpa;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static java.util.Optional.ofNullable;

@Entity
@Table(name = "feedbacks")
public class FeedbackJpaEntity {

    @Id
    private UUID id;

    @Column(name = "comment", nullable = false, length = 500)
    private String comment;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "sentiments_analyzed_at")
    private Instant sentimentsAnalyzedAt;

    @Column(name = "topics_classified_at")
    private Instant topicsClassifiedAt;

    @OneToMany(
            mappedBy = "feedback",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private Set<FeedbackSentimentScoreJpaEntity> sentimentScores = new LinkedHashSet<>();

    @OneToMany(
            mappedBy = "feedback",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private Set<FeedbackTopicJpaEntity> topics = new LinkedHashSet<>();

    protected FeedbackJpaEntity() {
    }

    public FeedbackJpaEntity(UUID id, String comment, Instant submittedAt) {
        this.id = id;
        this.comment = comment;
        this.submittedAt = submittedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getComment() {
        return comment;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Optional<Instant> getProcessedAt() {
        return ofNullable(processedAt);
    }

    public Optional<Instant> getSentimentsAnalyzedAt() {
        return ofNullable(sentimentsAnalyzedAt);
    }

    public Optional<Instant> getTopicsClassifiedAt() {
        return ofNullable(topicsClassifiedAt);
    }

    public Set<FeedbackTopicJpaEntity> getTopics() {
        return new LinkedHashSet<>(topics);
    }

    public Set<FeedbackSentimentScoreJpaEntity> getSentimentScores() {
        return new LinkedHashSet<>(sentimentScores);
    }

    public record SentimentScoreRecord(String sentiment, BigDecimal score) {
    }

    public SentimentScoreRecord sentimentScoreOf(String sentiment, BigDecimal score) {
        return new SentimentScoreRecord(sentiment, score);
    }

    public void setSentimentScores(Instant sentimentsAnalyzedAt, Set<SentimentScoreRecord> sentimentScores) {

        var newSentimentsAnalyzedAt = ofNullable(sentimentsAnalyzedAt).orElse(Instant.now());

        var newSentimentScores = new LinkedHashSet<>(sentimentScores);

        var internalSentimentScoreIt = this.sentimentScores.iterator();
        while (internalSentimentScoreIt.hasNext()) {
            var persistedSentimentStore = internalSentimentScoreIt.next();
            if (newSentimentScores.isEmpty()) {
                internalSentimentScoreIt.remove();
                continue;
            }
            var iterator = newSentimentScores.iterator();
            boolean found = false;
            while (iterator.hasNext()) {
                var sentimentStore = iterator.next();
                if (persistedSentimentStore.getSentiment().equals(sentimentStore.sentiment())) {
                    persistedSentimentStore.setScore(sentimentStore.score());
                    persistedSentimentStore.setProcessedAt(newSentimentsAnalyzedAt);
                    iterator.remove();
                    found = true;
                    break;
                }
            }
            if(!found){
                internalSentimentScoreIt.remove();
            }
        }

        Set<FeedbackSentimentScoreJpaEntity> newSentiments = newSentimentScores
                .stream()
                .map(record -> new FeedbackSentimentScoreJpaEntity(
                        UUID.randomUUID(),
                        this,
                        record.sentiment(),
                        record.score(),
                        newSentimentsAnalyzedAt
                ))
                .collect(Collectors.toSet());

        if (!newSentiments.isEmpty()) {
            this.sentimentScores.addAll(newSentiments);
        }

        this.sentimentsAnalyzedAt = this.sentimentScores
                .stream()
                .map(FeedbackSentimentScoreJpaEntity::getProcessedAt)
                .max(Instant::compareTo)
                .orElse(newSentimentsAnalyzedAt);

        this.markAsProcessed();
    }

    public void setTopics(Instant topicsClassifiedAt, Set<String> topics) {
        var newTopicsClassifiedAt = ofNullable(topicsClassifiedAt).orElse(Instant.now());

        var newTopics = new LinkedHashSet<>(topics);

        var internalTopicsIt = this.topics.iterator();
        while (internalTopicsIt.hasNext()) {
            var persistedTopic = internalTopicsIt.next();
            if (newTopics.isEmpty()) {
                internalTopicsIt.remove();
                continue;
            }
            var newTopicsIterator = newTopics.iterator();
            boolean found = false;
            while (newTopicsIterator.hasNext()) {
                var newTopic = newTopicsIterator.next();
                if (persistedTopic.getTopic().equals(newTopic)) {
                    persistedTopic.setProcessedAt(newTopicsClassifiedAt);
                    newTopicsIterator.remove();
                    found = true;
                    break;
                }
            }
            if(!found){
                internalTopicsIt.remove();
            }
        }

        var newTopicEntities = newTopics
                .stream()
                .map(topic -> new FeedbackTopicJpaEntity(
                        UUID.randomUUID(),
                        this,
                        topic,
                        newTopicsClassifiedAt
                ))
                .collect(Collectors.toSet());

        if (!newTopicEntities.isEmpty()) {
            this.topics.addAll(newTopicEntities);
        }

        this.topicsClassifiedAt = this.topics
                .stream()
                .map(FeedbackTopicJpaEntity::getProcessedAt)
                .max(Instant::compareTo)
                .orElse(newTopicsClassifiedAt);

        this.markAsProcessed();
    }

    private void markAsProcessed() {
        if (this.sentimentsAnalyzedAt == null || this.topicsClassifiedAt == null) {
            this.processedAt = null;
            return;
        }
        this.processedAt = this.sentimentsAnalyzedAt.isAfter(this.topicsClassifiedAt) ? this.sentimentsAnalyzedAt : this.topicsClassifiedAt;
    }
}
