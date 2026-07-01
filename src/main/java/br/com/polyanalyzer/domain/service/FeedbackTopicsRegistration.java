package br.com.polyanalyzer.domain.service;

import br.com.polyanalyzer.domain.model.FeedbackWithSentiments;

import java.util.Objects;
import java.util.Set;

public sealed interface FeedbackTopicsRegistration {

    void classifyAndRegister(FeedbackWithSentiments event);

    static FeedbackTopicsRegistration buildOf(
            FeedbackTopicClassifier topicClassifier,
            FeedbackStore repository,
            FeedbackEventPublisher eventPublisher) {
        return new DefaultFeedbackTopicsRegistration(topicClassifier, repository, eventPublisher);
    }

    record DefaultFeedbackTopicsRegistration(
            FeedbackTopicClassifier topicClassifier,
            FeedbackStore repository,
            FeedbackEventPublisher eventPublisher) implements FeedbackTopicsRegistration {

        public DefaultFeedbackTopicsRegistration {
            Objects.requireNonNull(topicClassifier, "topicClassifier must not be null");
            Objects.requireNonNull(repository, "repository must not be null");
            Objects.requireNonNull(eventPublisher, "eventPublisher must not be null");
        }

        public void classifyAndRegister(FeedbackWithSentiments feedback) {
            Set<String> topics = topicClassifier.topicsOf(feedback);
            var persistedFeedback = repository.store(feedback.withTopics(topics));
            eventPublisher.publish(persistedFeedback);
        }
    }
}