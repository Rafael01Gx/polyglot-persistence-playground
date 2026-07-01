package br.com.polyanalyzer.infrastructure.adapter.resolver.jpa;

import br.com.polyanalyzer.domain.model.TopicCount;
import br.com.polyanalyzer.domain.resolver.TopicCountsResolver;
import br.com.polyanalyzer.infrastructure.adapter.persistence.jpa.SpringDataFeedbackTopicRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class TopicCountsResolverJpaAdapter implements TopicCountsResolver {

    private final SpringDataFeedbackTopicRepository springDataFeedbackTopicRepository;

    public TopicCountsResolverJpaAdapter(SpringDataFeedbackTopicRepository springDataFeedbackTopicRepository) {
        this.springDataFeedbackTopicRepository = springDataFeedbackTopicRepository;
    }

    @Override
    public List<TopicCount> topicCounts(Instant startTime, Instant endTime) {
        return springDataFeedbackTopicRepository.contAllByDistinctTopic(startTime, endTime);
    }

}
