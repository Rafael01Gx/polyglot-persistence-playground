package br.com.polyanalyzer.infrastructure.adapter.messaging;

import br.com.polyanalyzer.domain.model.FeedbackWithSentimentsAndTopics;
import br.com.polyanalyzer.infrastructure.adapter.service.OutboxEventService;
import br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto.FeedbackProcessed;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class FeedbackWithSentimentsAndTopicsEventConsumer {

    private final OutboxEventService outboxEventService;
    private final ApplicationEventPublisher eventPublisher;

    public FeedbackWithSentimentsAndTopicsEventConsumer(OutboxEventService outboxEventService,
                                                        ApplicationEventPublisher eventPublisher) {
        this.outboxEventService = outboxEventService;
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = "${app.messaging.sentiments-analyzed-and-topics-classified-queue}")
    void onMessage(Message msg) throws IOException, InterruptedException {
        FeedbackWithSentimentsAndTopics feedbackWithSentimentsAndTopics = outboxEventService.convert(msg.getBody(), FeedbackWithSentimentsAndTopics.class);
        eventPublisher.publishEvent(new FeedbackProcessed(feedbackWithSentimentsAndTopics));
    }

}