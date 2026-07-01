package br.com.polyanalyzer.domain.service;

import br.com.polyanalyzer.domain.model.Feedback;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public interface FeedbackTopicClassifier {

    Set<String> topicsOf(@NotNull Feedback feedback);

}
