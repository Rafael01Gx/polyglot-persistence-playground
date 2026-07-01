package br.com.polyanalyzer.infrastructure.adapter.resolver.jpa;

import br.com.polyanalyzer.domain.model.Feedback;
import br.com.polyanalyzer.domain.resolver.RecentFeedbacksResolver;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.FeedbackJpaEntity;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.FeedbackTopicJpaEntity;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.SpringDataFeedbackRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RecentFeedbacksResolverJpaAdapter implements RecentFeedbacksResolver {

    private final SpringDataFeedbackRepository jpaRepository;

    public RecentFeedbacksResolverJpaAdapter(SpringDataFeedbackRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Feedback> recentFeedbacks(int fetchSize, Instant startTime, Instant endTime) {
        return jpaRepository
                .recentCompleteFeedbacks(PageRequest.of(0, fetchSize), startTime, endTime)
                .map(this::mapToDomain)
                .toList();
    }

    private Feedback mapToDomain(FeedbackJpaEntity feedbackJpaEntity) {
        Feedback feedback = Feedback
                .feedbackOfIdAndComment(feedbackJpaEntity.getId(), feedbackJpaEntity.getComment())
                .withSubmittedAt(feedbackJpaEntity.getSubmittedAt())
                .withSentiments(
                        feedbackJpaEntity.getSentimentScores()
                                .stream()
                                .map(s -> Map.of(s.getSentiment(), s.getScore()))
                                .reduce(new LinkedHashMap<>(), (a, b) -> {
                                    a.putAll(b);
                                    return a;
                                }),
                        feedbackJpaEntity.getSentimentsAnalyzedAt().orElse(null))
                .withTopics(feedbackJpaEntity.getTopics().stream()
                        .map(FeedbackTopicJpaEntity::getTopic)
                        .collect(Collectors.toSet()), feedbackJpaEntity.getTopicsClassifiedAt().orElse(null))
                .withProcessedAt(feedbackJpaEntity.getProcessedAt().orElse(null));
        return feedback;
    }
}
