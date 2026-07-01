package br.com.polyanalyzer.domain.counter;

import java.time.Instant;

public interface FeedbackCounter {
    long feedbackCount(Instant startTime, Instant endTime);
}
