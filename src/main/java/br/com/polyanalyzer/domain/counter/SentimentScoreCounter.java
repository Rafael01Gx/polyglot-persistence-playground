package br.com.polyanalyzer.domain.counter;

import java.math.BigDecimal;
import java.time.Instant;

public interface SentimentScoreCounter {

    BigDecimal avgSentimentScore(Instant startTime, Instant endTime);

}
