package br.com.polyanalyzer.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static java.util.Optional.ofNullable;

public record FeedbackWithTopics(UUID id,
                                 String comment,
                                 Instant submittedAt,
                                 Set<String> topics,
                                 Optional<Instant> topicsClassifiedAt) implements Feedback {

    public FeedbackWithTopics {
        var feedbackWithSentiments =
                new FeedbackWithComment(id, comment, submittedAt);

        id = feedbackWithSentiments.id();
        comment = feedbackWithSentiments.comment();
        submittedAt = feedbackWithSentiments.submittedAt();
        topics = Collections.unmodifiableSet(ofNullable(topics).orElseGet(Set::of));
        topicsClassifiedAt = ofNullable(topicsClassifiedAt).orElseGet(Optional::empty);
    }

    @Override
    public Feedback withSubmittedAt(Instant submittedAt) {
        return new FeedbackWithTopics(
                this.id,
                this.comment,
                submittedAt,
                this.topics,
                this.topicsClassifiedAt);
    }

    @Override
    public FeedbackWithSentimentsAndTopics withSentiments(Map<String, BigDecimal> sentiments,
                                                          Instant sentimentsAnalyzedAt) {
        return new FeedbackWithSentimentsAndTopics(
                this.id,
                this.comment,
                this.submittedAt,
                sentiments,
                this.topics,
                ofNullable(sentimentsAnalyzedAt)
                        .or(() -> Optional.of(Instant.now())),
                this.topicsClassifiedAt,
                null);
    }

    @Override
    public FeedbackWithTopics withTopics(Set<String> topics,
                                         Instant topicsClassifiedAt) {
        return new FeedbackWithTopics(
                this.id,
                this.comment,
                this.submittedAt,
                topics,
                ofNullable(topicsClassifiedAt)
                        .or(() -> Optional.of(Instant.now())));
    }

    @Override
    public Feedback withProcessedAt(Instant processedAt) {
        return withTopics(Set.of()).withProcessedAt(processedAt);
    }

}
