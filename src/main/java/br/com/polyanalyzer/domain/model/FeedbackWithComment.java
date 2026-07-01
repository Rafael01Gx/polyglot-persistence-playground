package br.com.polyanalyzer.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static java.util.Optional.ofNullable;

public record FeedbackWithComment(UUID id,
                                  String comment,
                                  Instant submittedAt) implements Feedback {

    public FeedbackWithComment {
        id = ofNullable(id)
                .orElseGet(UUID::randomUUID);
        comment = ofNullable(comment)
                .filter(Predicate.not(String::isBlank))
                .orElseThrow(() -> new IllegalArgumentException("comment cannot be empty"));
        submittedAt = ofNullable(submittedAt)
                .orElseGet(Instant::now);
    }

    public FeedbackWithComment withSubmittedAt(Instant submittedAt) {
        return new FeedbackWithComment(
                this.id,
                this.comment,
                submittedAt);
    }

    public Feedback withTopics(
            Set<String> topics,
            Instant topicsClassifiedAt) {
        return new FeedbackWithTopics(
                this.id,
                this.comment,
                this.submittedAt,
                topics,
                Optional.ofNullable(topicsClassifiedAt));
    }

    public FeedbackWithSentiments withSentiments(
            Map<String, BigDecimal> sentiments,
            Instant sentimentsAnalyzedAt) {
        return new FeedbackWithSentiments(
                this.id,
                this.comment,
                this.submittedAt,
                sentiments,
                ofNullable(sentimentsAnalyzedAt));
    }

    @Override
    public Feedback withProcessedAt(Instant processedAt) {
        return withTopics(Set.of())
                .withProcessedAt(processedAt);
    }

}
