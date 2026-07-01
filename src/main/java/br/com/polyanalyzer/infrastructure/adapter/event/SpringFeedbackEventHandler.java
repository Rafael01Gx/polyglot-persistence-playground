package br.com.polyanalyzer.infrastructure.adapter.event;

import br.com.polyanalyzer.domain.model.FeedbackWithComment;
import br.com.polyanalyzer.domain.model.FeedbackWithSentimentsAndTopics;
import br.com.polyanalyzer.domain.model.FeedbackWithSentiments;
import br.com.polyanalyzer.infrastructure.adapter.service.OutboxEventService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class SpringFeedbackEventHandler {

    private final OutboxEventService outboxEventService;

    public SpringFeedbackEventHandler(OutboxEventService outboxEventService) {
        this.outboxEventService = outboxEventService;
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void on(FeedbackWithComment feedbackWithComment) {
        outboxEventService.saveEvent(feedbackWithComment);
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void on(FeedbackWithSentiments feedbackWithSentiments) {
        outboxEventService.saveEvent(feedbackWithSentiments);
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void on(FeedbackWithSentimentsAndTopics feedbackWithSentimentsAndTopics) {
        outboxEventService.saveEvent(feedbackWithSentimentsAndTopics);
    }

}
