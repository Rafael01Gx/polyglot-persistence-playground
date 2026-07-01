package br.com.polyanalyzer.domain.resolver;

import br.com.polyanalyzer.domain.model.SentimentTrends;

import java.time.Instant;
import java.util.List;

public interface SentimentTrendsResolver {

    List<SentimentTrends> sentimentTrends(Instant startTime, Instant endTime);

}
