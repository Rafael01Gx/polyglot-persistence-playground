package br.com.polyanalyzer.infrastructure.adapter.service;

import br.com.polyanalyzer.domain.model.FeedbackWithComment;
import br.com.polyanalyzer.domain.model.FeedbackWithSentiments;
import br.com.polyanalyzer.domain.model.FeedbackWithSentimentsAndTopics;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.OutboxEvent;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.OutboxEventRepository;
import br.com.polyanalyzer.infrastructure.config.RabbitTopologyConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Optional;

@EnableScheduling
@Service
public class OutboxEventService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxEventService.class);
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final RabbitTopologyConfig.MessagingProperties messagingProperties;

    public OutboxEventService(ObjectMapper objectMapper, OutboxEventRepository outboxEventRepository,
                              RabbitTemplate rabbitTemplate,
                              RabbitTopologyConfig.MessagingProperties messagingProperties) {
        this.objectMapper = objectMapper;
        this.outboxEventRepository = outboxEventRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.messagingProperties = messagingProperties;
    }

    @Scheduled(fixedDelayString = "${app.messaging.outbox-publisher-delay-ms}")
    @Transactional
    void drain() {
        var publishedEvents = publishEvents();
        LOGGER.atDebug()
                .addKeyValue("outboxIds", publishedEvents.stream().map(OutboxEvent::id).toList())
                .log("Published {} outbox events", publishedEvents.getContent().size());
    }

    public Slice<OutboxEvent> publishEvents() {
        Slice<OutboxEvent> events = outboxEventRepository
                .lockBatchForClaim(Pageable.ofSize(messagingProperties.outboxBatchSize()));
        events.stream().forEach(this::publishOne);
        return events;
    }

    protected void publishOne(OutboxEvent event) {
        var now = Instant.now();
        try {
            rabbitTemplate.convertAndSend(
                    exchangeFor(event),
                    routingKeyFor(event),
                    event.payload(),
                    message -> {
                        message.getMessageProperties().setMessageId(event.id().toString());
                        return message;
                    }
            );
            outboxEventRepository.markAsPublished(event.id(), now);
        } catch (Exception exception) {
            LOGGER.error("Error publishing event", exception);
        }
    }

    private String exchangeFor(OutboxEvent event) {
        return switch (event.eventType()) {
            case FEEDBACK_RECEIVED -> messagingProperties.feedbackReceivedExchange();
            case SENTIMENTS_ANALYZED -> messagingProperties.sentimentsAnalyzedExchange();
            case SENTIMENTS_ANALYZED_AND_TOPICS_CLASSIFIED ->  messagingProperties.sentimentsAnalyzedAndTopicsClassifiedExchange();
        };
    }

    private String routingKeyFor(OutboxEvent e) {
        return switch (e.eventType()) {
            case FEEDBACK_RECEIVED -> messagingProperties.feedbackReceivedRoutingKey();
            case SENTIMENTS_ANALYZED -> messagingProperties.sentimentsAnalyzedRoutingKey();
            case SENTIMENTS_ANALYZED_AND_TOPICS_CLASSIFIED -> messagingProperties.sentimentsAnalyzedAndTopicsClassifiedRoutingKey();
        };
    }

    public void saveEvent(Object payload) {
        Optional.ofNullable(
                switch (payload) {
                    case FeedbackWithComment f ->
                            OutboxEvent.of(OutboxEvent.EventType.FEEDBACK_RECEIVED, convert(f));
                    case FeedbackWithSentiments f ->
                            OutboxEvent.of(OutboxEvent.EventType.SENTIMENTS_ANALYZED, convert(f));
                    case FeedbackWithSentimentsAndTopics f->
                            OutboxEvent.of(OutboxEvent.EventType.SENTIMENTS_ANALYZED_AND_TOPICS_CLASSIFIED, convert(f));
                    default -> null;
                }).ifPresent(outboxEventRepository::save);
    }

    private String convert(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to serialize %s".formatted(payload.getClass()), e);
        }
    }

    public <T> T convert(byte[] data, Class<T> clazz) {
        try {
            return objectMapper.readValue(data, clazz);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to deserialize payload to %s type".formatted(clazz), e);
        }
    }

}
