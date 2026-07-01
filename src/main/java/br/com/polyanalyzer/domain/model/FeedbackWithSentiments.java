package br.com.polyanalyzer.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static java.util.Optional.ofNullable;

public record FeedbackWithSentiments(UUID id,
                                     String comment,
                                     Instant submittedAt,
                                     Map<String, BigDecimal> sentiments,
                                     Optional<Instant> sentimentsAnalyzedAt) implements Feedback {

    public FeedbackWithSentiments {
        FeedbackWithComment comment1 = new FeedbackWithComment(id, comment, submittedAt);
        id = comment1.id();
        comment = comment1.comment();
        submittedAt = comment1.submittedAt();
        sentiments = Map.copyOf(ofNullable(sentiments).orElse(Map.of()));
        sentimentsAnalyzedAt = ofNullable(sentimentsAnalyzedAt).orElseGet(Optional::empty);
    }

    @Override
    public FeedbackWithSentiments withSubmittedAt(Instant submittedAt) {
        return new FeedbackWithSentiments(
                this.id,
                this.comment,
                submittedAt,
                this.sentiments,
                this.sentimentsAnalyzedAt
        );
    }

    @Override
    public Feedback withSentiments(Map<String, BigDecimal> sentiments,
                                   Instant sentimentsAnalyzedAt) {
        return new FeedbackWithSentiments(
                this.id,
                this.comment,
                this.submittedAt,
                sentiments,
                ofNullable(sentimentsAnalyzedAt)
        );
    }

    public FeedbackWithSentimentsAndTopics withTopics(
            Set<String> topics,
            Instant topicsClassifiedAt) {
        return new FeedbackWithSentimentsAndTopics(
                this.id,
                this.comment,
                this.submittedAt,
                this.sentiments,
                topics,
                this.sentimentsAnalyzedAt,
                Optional.ofNullable(topicsClassifiedAt),
                null);
    }

    @Override
    public Feedback withProcessedAt(Instant processedAt) {
        return withTopics(Set.of())
                .withProcessedAt(processedAt);
    }

}
