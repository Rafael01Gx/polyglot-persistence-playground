package br.com.polyanalyzer.infrastructure.adapter.counter.jpa;

import br.com.polyanalyzer.domain.counter.SentimentScoreCounter;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.SpringDataFeedbackSentimentScoreRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Service
public class SentimentScoreCounterJpaAdapter implements SentimentScoreCounter {

    private final SpringDataFeedbackSentimentScoreRepository springDataSentimentScoreRepository;

    public SentimentScoreCounterJpaAdapter(
            SpringDataFeedbackSentimentScoreRepository springDataSentimentScoreRepository) {
        this.springDataSentimentScoreRepository = springDataSentimentScoreRepository;
    }

    @Override
    public BigDecimal avgSentimentScore(Instant startTime, Instant endTime) {
        // Contadores globais não usam filtros temporais
        return springDataSentimentScoreRepository.avgSentimentPercentage(startTime, endTime)
                .orElse(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_DOWN);
    }

}
