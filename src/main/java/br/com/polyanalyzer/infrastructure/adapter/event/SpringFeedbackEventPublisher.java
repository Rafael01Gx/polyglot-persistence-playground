package br.com.polyanalyzer.infrastructure.adapter.event;

import br.com.polyanalyzer.domain.model.Feedback;
import br.com.polyanalyzer.domain.service.FeedbackEventPublisher;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import static java.util.Optional.ofNullable;

@Service
public class SpringFeedbackEventPublisher implements FeedbackEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    public SpringFeedbackEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void publish(Feedback event) {
        ofNullable(event).ifPresent(eventPublisher::publishEvent);
    }
}
