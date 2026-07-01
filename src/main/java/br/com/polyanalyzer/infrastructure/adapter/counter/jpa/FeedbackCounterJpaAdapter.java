package br.com.polyanalyzer.infrastructure.adapter.counter.jpa;

import br.com.polyanalyzer.domain.counter.FeedbackCounter;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.SpringDataFeedbackRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class FeedbackCounterJpaAdapter implements
        FeedbackCounter {

    private final SpringDataFeedbackRepository springDataFeedbackRepository;

    public FeedbackCounterJpaAdapter(SpringDataFeedbackRepository springDataFeedbackRepository) {
        this.springDataFeedbackRepository = springDataFeedbackRepository;
    }

    @Override
    public long feedbackCount(Instant startTime, Instant endTime) {
        return springDataFeedbackRepository.countAt(startTime, endTime);
    }

}
