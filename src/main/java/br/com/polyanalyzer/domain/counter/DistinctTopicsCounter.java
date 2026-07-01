package br.com.polyanalyzer.domain.counter;

import java.time.Instant;

public interface DistinctTopicsCounter {

    long distinctTopicCount(Instant startTime, Instant endTime);

}
