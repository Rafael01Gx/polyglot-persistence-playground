package br.com.polyanalyzer.domain.service;

import br.com.polyanalyzer.domain.model.Feedback;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

public interface FeedbackSentimentScoreAnalyzer {
    Map<String, BigDecimal> analyze(@NotNull Feedback feedback);
}
