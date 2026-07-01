package br.com.polyanalyzer.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public sealed interface Feedback permits
        FeedbackWithComment,
        FeedbackWithSentiments,
        FeedbackWithTopics,
        FeedbackWithSentimentsAndTopics {

    static Feedback feedbackOf(String comment) {
        return feedbackOfIdAndComment(
                null,
                comment);
    }

    static Feedback feedbackOfIdAndComment(UUID id, String comment) {
        return new FeedbackWithComment(
                id,
                comment,
                null);
    }

    UUID id();

    String comment();

    Instant submittedAt();

    default Map<String, BigDecimal> sentiments() {
        return Collections.emptyMap();
    }

    default Optional<Instant> sentimentsAnalyzedAt() {
        return Optional.empty();
    }

    default Set<String> topics() {
        return Collections.emptySet();
    }

    default Optional<Instant> topicsClassifiedAt() {
        return Optional.empty();
    }

    default Optional<Instant> processedAt() {
        return Optional.empty();
    }

    Feedback withSubmittedAt(Instant submittedAt);

    default Feedback withSentiments(Map<String, BigDecimal> sentiments) {
        return withSentiments(
                sentiments,
                Instant.now());
    }

    Feedback withSentiments(Map<String, BigDecimal> sentiments,
                            Instant sentimentsAnalyzedAt);

    default Feedback withTopics(Set<String> topics) {
        return withTopics(
                topics,
                Instant.now());
    }

    Feedback withTopics(Set<String> topics, Instant topicsClassifiedAt);

    Feedback withProcessedAt(Instant processedAt);
}
