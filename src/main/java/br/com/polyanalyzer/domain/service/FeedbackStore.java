package br.com.polyanalyzer.domain.service;

import br.com.polyanalyzer.domain.model.Feedback;

public interface FeedbackStore {

    Feedback store(Feedback feedback);

}
