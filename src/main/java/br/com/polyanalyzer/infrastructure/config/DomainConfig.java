package br.com.polyanalyzer.infrastructure.config;

import br.com.polyanalyzer.domain.service.FeedbackEventPublisher;
import br.com.polyanalyzer.domain.service.FeedbackRegistration;
import br.com.polyanalyzer.domain.service.FeedbackSentimentScoreAnalyzer;
import br.com.polyanalyzer.domain.service.FeedbackSentimentsRegistration;
import br.com.polyanalyzer.domain.service.FeedbackStore;
import br.com.polyanalyzer.domain.service.FeedbackTopicClassifier;
import br.com.polyanalyzer.domain.service.FeedbackTopicsRegistration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DomainConfig {

    @Bean
    public FeedbackRegistration feedbackRegistration(FeedbackStore repository,
                                                     FeedbackEventPublisher eventPublisher) {
        return FeedbackRegistration
                .with(repository)
                .and(eventPublisher).build();
    }

    @Bean
    public FeedbackSentimentsRegistration feedbackSentimentsRegistration(
            FeedbackStore repository,
            FeedbackSentimentScoreAnalyzer analyzer,
            FeedbackEventPublisher eventPublisher) {

        return FeedbackSentimentsRegistration
                .with(analyzer)
                .with(repository)
                .with(eventPublisher)
                .build();
    }

    @Bean
    public FeedbackTopicsRegistration feedbackTopicsRegistration(
            FeedbackStore repository,
            FeedbackTopicClassifier topicClassifier,
            FeedbackEventPublisher eventPublisher) {
        return FeedbackTopicsRegistration
                .buildOf(topicClassifier, repository, eventPublisher);
    }
}
