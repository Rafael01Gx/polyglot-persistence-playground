package br.com.polyanalyzer.domain.service;

import br.com.polyanalyzer.domain.model.Feedback;

import java.util.Objects;
import java.util.UUID;


public sealed interface FeedbackRegistration {

    UUID register(String comment);

    static WithRepository with(FeedbackStore feedbackStore) {
        return new WithRepository(feedbackStore);
    }

    record WithRepository(FeedbackStore repository) {

        public WithRepository {
            repository = Objects.requireNonNull(repository, "FeedbackRepository must not be null");
        }

        public WithRepositoryAndEventPublisher and(FeedbackEventPublisher eventPublisher) {
            return new WithRepositoryAndEventPublisher(repository, eventPublisher);
        }
    }

    record WithRepositoryAndEventPublisher(FeedbackStore repository,
                                           FeedbackEventPublisher eventPublisher) {

        public WithRepositoryAndEventPublisher {
            repository = Objects.requireNonNull(repository, "FeedbackRepository must not be null");
            eventPublisher = Objects.requireNonNull(eventPublisher, "FeedbackEventPublisher must not be null");
        }

        public WithRepositoryAndEventPublisher and(FeedbackEventPublisher eventPublisher) {
            return new WithRepositoryAndEventPublisher(repository, eventPublisher);
        }

        public WithRepositoryAndEventPublisher and(FeedbackStore repository) {
            return new WithRepositoryAndEventPublisher(repository, eventPublisher);
        }

        public FeedbackRegistration build() {
            return new DefaultFeedbackRegistration(repository, eventPublisher);
        }
    }

    record DefaultFeedbackRegistration(FeedbackStore feedbackStore,
                                       FeedbackEventPublisher eventPublisher) implements FeedbackRegistration {

        public UUID register(String comment) {
            var storedFeedback = feedbackStore.store(Feedback.feedbackOf(comment));
            eventPublisher.publish(storedFeedback);
            return storedFeedback.id();
        }
    }
}
