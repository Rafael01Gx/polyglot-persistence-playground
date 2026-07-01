package br.com.polyanalyzer.infrastructure.adapter.messaging;

import br.com.polyanalyzer.domain.model.FeedbackWithSentiments;
import br.com.polyanalyzer.domain.service.FeedbackTopicsRegistration;
import br.com.polyanalyzer.infrastructure.adapter.service.OutboxEventService;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;

@Component
public class FeedbackSentimentsAnalyzedEventConsumer {

    private final OutboxEventService outboxEventService;
    private final FeedbackTopicsRegistration feedbackTopicsRegistration;

    public FeedbackSentimentsAnalyzedEventConsumer(OutboxEventService outboxEventService,
                                                   FeedbackTopicsRegistration feedbackTopicsRegistration) {
        this.outboxEventService = outboxEventService;
        this.feedbackTopicsRegistration = feedbackTopicsRegistration;
    }

    @RabbitListener(queues = "${app.messaging.sentiments-analyzed-queue}")
    @Transactional
    void onMessage(Message msg) throws IOException, InterruptedException {
        FeedbackWithSentiments feedbackWithSentiments =
                outboxEventService.convert(msg.getBody(), FeedbackWithSentiments.class);
        feedbackTopicsRegistration.classifyAndRegister(feedbackWithSentiments);
    }

}