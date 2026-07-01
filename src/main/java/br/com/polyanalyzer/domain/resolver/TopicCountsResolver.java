package br.com.polyanalyzer.domain.resolver;

import br.com.polyanalyzer.domain.model.TopicCount;

import java.time.Instant;
import java.util.List;

public interface TopicCountsResolver {
    List<TopicCount> topicCounts(Instant startTime, Instant endTime);
}
