package br.com.polyanalyzer.domain.service;

import br.com.polyanalyzer.domain.model.Feedback;

public interface FeedbackEventPublisher {

    void publish(Feedback feedback);

}
