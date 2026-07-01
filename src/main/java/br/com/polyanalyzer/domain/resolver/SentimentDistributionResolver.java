package br.com.polyanalyzer.domain.resolver;

import br.com.polyanalyzer.domain.model.SentimentScore;

import java.time.Instant;
import java.util.List;

public interface SentimentDistributionResolver {

    List<SentimentScore> sentimentDistribution(Instant startTime, Instant endTime);

}
