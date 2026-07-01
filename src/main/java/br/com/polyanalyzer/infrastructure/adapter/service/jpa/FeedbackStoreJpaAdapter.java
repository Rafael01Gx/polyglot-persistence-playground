package br.com.polyanalyzer.infrastructure.adapter.service.jpa;

import br.com.polyanalyzer.domain.model.Feedback;
import br.com.polyanalyzer.domain.model.FeedbackWithComment;
import br.com.polyanalyzer.domain.model.FeedbackWithSentiments;
import br.com.polyanalyzer.domain.model.FeedbackWithSentimentsAndTopics;
import br.com.polyanalyzer.domain.model.FeedbackWithTopics;
import br.com.polyanalyzer.domain.service.FeedbackStore;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.FeedbackJpaEntity;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.SpringDataFeedbackRepository;
import org.springframework.stereotype.Service;

@Service
public class FeedbackStoreJpaAdapter implements FeedbackStore {

    private final SpringDataFeedbackRepository springDataFeedbackRepository;

    public FeedbackStoreJpaAdapter(SpringDataFeedbackRepository springDataFeedbackRepository) {
        this.springDataFeedbackRepository = springDataFeedbackRepository;
    }

    @Override
    public Feedback store(Feedback feedback) {
        switch (feedback) {
            case FeedbackWithComment feedbackWithComment -> storeFeedbackWithComment(feedbackWithComment);
            case FeedbackWithSentiments feedbackWithSentiments -> storeFeedbackWithSentiments(feedbackWithSentiments);
            case FeedbackWithTopics feedbackWithTopics -> storeFeedbackWithTopics(feedbackWithTopics);
            case FeedbackWithSentimentsAndTopics feedbackWithSentimentsAndTopics ->
                    storeFeedbackWithSentimentsAndTopics(feedbackWithSentimentsAndTopics);
        }
        return feedback;
    }

    private void storeFeedbackWithSentimentsAndTopics(FeedbackWithSentimentsAndTopics feedbackWithSentimentsAndTopics) {
        storeFeedbackWithTopics(feedbackWithSentimentsAndTopics);
        storeFeedbackWithSentiments(feedbackWithSentimentsAndTopics);
    }

    private void storeFeedbackWithTopics(Feedback feedbackWithTopics) {
        FeedbackJpaEntity feedback = springDataFeedbackRepository.findById(feedbackWithTopics.id())
                .orElseThrow(() -> new IllegalStateException(
                        "Feedback with id %s not found to store sentiments".formatted(feedbackWithTopics.id())
                ));
        feedback.setTopics(feedbackWithTopics.topicsClassifiedAt().orElse(null), feedbackWithTopics.topics());
    }

    private void storeFeedbackWithSentiments(Feedback feedbackWithSentiments) {

        FeedbackJpaEntity feedback = springDataFeedbackRepository.findById(feedbackWithSentiments.id())
                .orElseThrow(() -> new IllegalStateException(
                        "Feedback with id %s not found to store sentiments".formatted(feedbackWithSentiments.id())
                ));

        feedback.setSentimentScores(feedbackWithSentiments.sentimentsAnalyzedAt().orElse(null),
                feedbackWithSentiments.sentiments().entrySet().stream()
                        .map(entry -> feedback.sentimentScoreOf(entry.getKey(), entry.getValue()))
                        .collect(java.util.stream.Collectors.toSet())
        );

    }

    private FeedbackJpaEntity storeFeedbackWithComment(Feedback feedbackWithComment) {
        return springDataFeedbackRepository.findById(feedbackWithComment.id())
                .orElseGet(() -> {
                    FeedbackJpaEntity entity = new FeedbackJpaEntity(
                            feedbackWithComment.id(),
                            feedbackWithComment.comment(),
                            feedbackWithComment.submittedAt()
                    );
                    return springDataFeedbackRepository.save(entity);
                });
    }

}
