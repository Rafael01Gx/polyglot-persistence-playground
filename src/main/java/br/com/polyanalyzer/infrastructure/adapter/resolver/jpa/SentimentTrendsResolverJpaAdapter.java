package br.com.polyanalyzer.infrastructure.adapter.resolver.jpa;

import br.com.polyanalyzer.domain.model.SentimentTrends;
import br.com.polyanalyzer.domain.resolver.SentimentTrendsResolver;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.SpringDataFeedbackSentimentScoreRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class SentimentTrendsResolverJpaAdapter implements SentimentTrendsResolver {

    private final SpringDataFeedbackSentimentScoreRepository springDataSentimentScoreRepository;

    public SentimentTrendsResolverJpaAdapter(
            SpringDataFeedbackSentimentScoreRepository springDataSentimentScoreRepository) {
        this.springDataSentimentScoreRepository = springDataSentimentScoreRepository;
    }

    @Override
    public List<SentimentTrends> sentimentTrends(Instant startTime, Instant endTime) {
        return springDataSentimentScoreRepository.sentimentTrends(startTime, endTime);
    }

}
