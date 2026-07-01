package br.com.polyanalyzer.infrastructure.adapter.counter.jpa;

import br.com.polyanalyzer.domain.counter.DistinctTopicsCounter;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.SpringDataFeedbackTopicRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class DistinctTopicsCounterJpaAdapter implements DistinctTopicsCounter {

    private final SpringDataFeedbackTopicRepository springDataFeedbackTopicRepository;

    public DistinctTopicsCounterJpaAdapter(SpringDataFeedbackTopicRepository springDataFeedbackTopicRepository) {
        this.springDataFeedbackTopicRepository = springDataFeedbackTopicRepository;
    }

    @Override
    public long distinctTopicCount(Instant startTime, Instant endTime) {
        // Contadores globais não usam filtros temporais
        return springDataFeedbackTopicRepository.distinctTopicCount(startTime, endTime);
    }
}
