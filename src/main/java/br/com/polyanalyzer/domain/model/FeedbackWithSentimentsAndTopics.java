package br.com.polyanalyzer.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static java.util.Optional.ofNullable;

public record FeedbackWithSentimentsAndTopics(UUID id,
                                              String comment,
                                              Instant submittedAt,
                                              Map<String, BigDecimal> sentiments,
                                              Set<String> topics,
                                              Optional<Instant> sentimentsAnalyzedAt,
                                              Optional<Instant> topicsClassifiedAt,
                                              Optional<Instant> processedAt) implements Feedback {

    public FeedbackWithSentimentsAndTopics {
        var feedbackWithSentiments =
                new FeedbackWithComment(id, comment, submittedAt)
                        .withSentiments(sentiments, sentimentsAnalyzedAt.orElse(null));

        id = feedbackWithSentiments.id();
        comment = feedbackWithSentiments.comment();
        submittedAt = feedbackWithSentiments.submittedAt();
        sentiments = feedbackWithSentiments.sentiments();
        sentimentsAnalyzedAt = feedbackWithSentiments.sentimentsAnalyzedAt();

        topics = Collections.unmodifiableSet(ofNullable(topics).orElseGet(Set::of));
        topicsClassifiedAt = ofNullable(topicsClassifiedAt).orElseGet(Optional::empty);
        processedAt = ofNullable(processedAt).orElseGet(Optional::empty).isPresent()
                ? processedAt
                : sentimentsAnalyzedAt.isPresent() && topicsClassifiedAt.isPresent()
                ? Stream.concat(sentimentsAnalyzedAt.stream(), topicsClassifiedAt.stream())
                .sorted(Instant::compareTo).min(Comparator.reverseOrder())
                : Optional.empty();
    }

    public FeedbackWithSentimentsAndTopics withSubmittedAt(Instant submittedAt) {
        return new FeedbackWithSentimentsAndTopics(
                this.id,
                this.comment,
                submittedAt,
                this.sentiments,
                this.topics,
                this.sentimentsAnalyzedAt,
                this.topicsClassifiedAt,
                this.processedAt);
    }

    @Override
    public FeedbackWithSentimentsAndTopics withSentiments(Map<String, BigDecimal> sentiments) {
        return withSentiments(sentiments, Instant.now());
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
                this.processedAt);
    }

    @Override
    public FeedbackWithSentimentsAndTopics withTopics(Set<String> topics,
                                                      Instant topicsClassifiedAt) {
        return new FeedbackWithSentimentsAndTopics(
                this.id,
                this.comment,
                this.submittedAt,
                this.sentiments,
                topics,
                this.sentimentsAnalyzedAt,
                ofNullable(topicsClassifiedAt)
                        .or(() -> Optional.of(Instant.now())),
                this.processedAt);
    }

    @Override
    public FeedbackWithSentimentsAndTopics withProcessedAt(Instant processedAt) {
        return new FeedbackWithSentimentsAndTopics(
                this.id,
                this.comment,
                this.submittedAt,
                this.sentiments,
                this.topics,
                this.sentimentsAnalyzedAt,
                this.topicsClassifiedAt,
                ofNullable(processedAt));
    }
}
