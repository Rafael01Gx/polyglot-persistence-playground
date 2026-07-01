package br.com.polyanalyzer.infrastructure.adapter.resolver.jpa;

import br.com.polyanalyzer.domain.model.SentimentScore;
import br.com.polyanalyzer.domain.resolver.SentimentDistributionResolver;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.SpringDataFeedbackSentimentScoreRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class SentimentDistributionResolverJpaAdapter implements SentimentDistributionResolver {

    private final SpringDataFeedbackSentimentScoreRepository springDataSentimentScoreRepository;

    public SentimentDistributionResolverJpaAdapter(
            SpringDataFeedbackSentimentScoreRepository springDataSentimentScoreRepository) {
        this.springDataSentimentScoreRepository = springDataSentimentScoreRepository;
    }

    @Override
    public List<SentimentScore> sentimentDistribution(Instant startTime, Instant endTime) {
        return springDataSentimentScoreRepository.sentimentDistribution(startTime, endTime);
    }

}
