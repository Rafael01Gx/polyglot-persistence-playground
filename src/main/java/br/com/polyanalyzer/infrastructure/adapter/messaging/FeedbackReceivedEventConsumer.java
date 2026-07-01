package br.com.polyanalyzer.infrastructure.adapter.messaging;

import java.io.IOException;
import java.util.UUID;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.polyanalyzer.domain.model.FeedbackWithComment;
import br.com.polyanalyzer.domain.service.FeedbackSentimentsRegistration;
import br.com.polyanalyzer.infrastructure.adapter.service.OutboxEventService;

@Component
public class FeedbackReceivedEventConsumer {

    private final OutboxEventService outboxEventService;
    private final FeedbackSentimentsRegistration feedbackSentimentsRegistration;

    public FeedbackReceivedEventConsumer(OutboxEventService outboxEventService,
                                         FeedbackSentimentsRegistration feedbackSentimentsRegistration) {
        this.outboxEventService = outboxEventService;
        this.feedbackSentimentsRegistration = feedbackSentimentsRegistration;
    }

    @RabbitListener(queues = "${app.messaging.feedback-received-queue}")
    @Transactional
    void onMessage(Message msg) throws IOException, InterruptedException {
        var feedbackWithComment = outboxEventService.convert(msg.getBody(), FeedbackWithComment.class);
        feedbackSentimentsRegistration.analyzeAndRegister(feedbackWithComment);
    }
}