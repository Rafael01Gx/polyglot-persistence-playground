package br.com.polyanalyzer.infrastructure.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@EnableRabbit
@Configuration
@EnableConfigurationProperties(RabbitTopologyConfig.MessagingProperties.class)
public class RabbitTopologyConfig {

    @ConfigurationProperties("app.messaging")
    public record MessagingProperties(
            int outboxBatchSize,
            int outboxThresholdToPublish,
            String feedbackReceivedExchange,
            String feedbackReceivedQueue,
            String feedbackReceivedRoutingKey,
            String sentimentsAnalyzedExchange,
            String sentimentsAnalyzedQueue,
            String sentimentsAnalyzedRoutingKey,
            String sentimentsAnalyzedAndTopicsClassifiedExchange,
            String sentimentsAnalyzedAndTopicsClassifiedQueue,
            String sentimentsAnalyzedAndTopicsClassifiedRoutingKey) {
    }

    private final MessagingProperties messagingProperties;

    public RabbitTopologyConfig(MessagingProperties messagingProperties) {
        this.messagingProperties = messagingProperties;
    }

    @Bean
    DirectExchange feedbackReceivedExchange() {
        return new DirectExchange(messagingProperties.feedbackReceivedExchange(), true, false);
    }

    @Bean
    DirectExchange sentimentsAnalyzedExchange() {
        return new DirectExchange(messagingProperties.sentimentsAnalyzedExchange(), true, false);
    }

    @Bean
    DirectExchange sentimentsAnalyzedAndTopicsClassifiedExchange() {
        return new DirectExchange(messagingProperties.sentimentsAnalyzedAndTopicsClassifiedExchange(), true, false);
    }

    @Bean
    Queue feedbackReceivedQ() {
        return QueueBuilder.durable(messagingProperties.feedbackReceivedQueue()).build();
    }

    @Bean
    Queue sentimentsAnalyzedQ() {
        return QueueBuilder.durable(messagingProperties.sentimentsAnalyzedQueue()).build();
    }

    @Bean
    Queue sentimentsAnalyzedAndTopicsClassifiedQ() {
        return QueueBuilder.durable(messagingProperties.sentimentsAnalyzedAndTopicsClassifiedQueue()).build();
    }

    @Bean
    Binding bindReceived(
            DirectExchange feedbackReceivedExchange,
            Queue feedbackReceivedQ) {
        return BindingBuilder.bind(feedbackReceivedQ)
                .to(feedbackReceivedExchange)
                .with(messagingProperties.feedbackReceivedRoutingKey());
    }

    @Bean
    Binding bindAnalyzed(
            DirectExchange sentimentsAnalyzedExchange,
            Queue sentimentsAnalyzedQ) {
        return BindingBuilder.bind(sentimentsAnalyzedQ)
                .to(sentimentsAnalyzedExchange)
                .with(messagingProperties.sentimentsAnalyzedRoutingKey());
    }

    @Bean
    Binding bindAnalyzedAndClassified(
            DirectExchange sentimentsAnalyzedAndTopicsClassifiedExchange,
            Queue sentimentsAnalyzedAndTopicsClassifiedQ) {
        return BindingBuilder.bind(sentimentsAnalyzedAndTopicsClassifiedQ)
                .to(sentimentsAnalyzedAndTopicsClassifiedExchange)
                .with(messagingProperties.sentimentsAnalyzedAndTopicsClassifiedRoutingKey());
    }

}
