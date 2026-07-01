package br.com.polyanalyzer.domain.service;

import br.com.polyanalyzer.domain.model.Feedback;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

public sealed interface FeedbackSentimentsRegistration {

    void analyzeAndRegister(Feedback feedback);

    static WithAnalyzer with(FeedbackSentimentScoreAnalyzer analyzer) {
        return new WithAnalyzer(analyzer);
    }

    record WithAnalyzer(FeedbackSentimentScoreAnalyzer analyzer) {
        public WithAnalyzerAndRepository with(FeedbackStore repository) {
            return new WithAnalyzerAndRepository(analyzer, repository);
        }
    }

    record WithAnalyzerAndRepository(FeedbackSentimentScoreAnalyzer analyzer,
                                     FeedbackStore repository) {

        public WithAnalyzerAndRepositoryAndEventPublisher with(FeedbackEventPublisher eventPublisher) {
            return new WithAnalyzerAndRepositoryAndEventPublisher(analyzer, repository, eventPublisher);
        }
    }

    record WithAnalyzerAndRepositoryAndEventPublisher(
            FeedbackSentimentScoreAnalyzer analyzer,
            FeedbackStore repository,
            FeedbackEventPublisher eventPublisher) {

        public WithAnalyzerAndRepositoryAndEventPublisher with(FeedbackSentimentScoreAnalyzer analyzer) {
            return new WithAnalyzerAndRepositoryAndEventPublisher(analyzer, repository, eventPublisher);
        }

        public WithAnalyzerAndRepositoryAndEventPublisher with(FeedbackStore repository) {
            return new WithAnalyzerAndRepositoryAndEventPublisher(analyzer, repository, eventPublisher);
        }

        public WithAnalyzerAndRepositoryAndEventPublisher with(FeedbackEventPublisher eventPublisher) {
            return new WithAnalyzerAndRepositoryAndEventPublisher(analyzer, repository, eventPublisher);
        }

        public FeedbackSentimentsRegistration build() {
            return new DefaultFeedbackSentimentsRegistration(analyzer, repository, eventPublisher);
        }
    }

    record DefaultFeedbackSentimentsRegistration(FeedbackSentimentScoreAnalyzer analyzer,
                                                 FeedbackStore repository,
                                                 FeedbackEventPublisher eventPublisher) implements FeedbackSentimentsRegistration {

        public DefaultFeedbackSentimentsRegistration {
            Objects.requireNonNull(analyzer, "analyzer must not be null");
            Objects.requireNonNull(repository, "repository must not be null");
            Objects.requireNonNull(eventPublisher, "eventPublisher must not be null");
        }

        public void analyzeAndRegister(Feedback feedback) {
            Map<String, BigDecimal> sentiments = analyzer.analyze(feedback);
            var updatedFeedback = repository.store(feedback.withSentiments(sentiments));
            eventPublisher.publish(updatedFeedback);
        }
    }
}