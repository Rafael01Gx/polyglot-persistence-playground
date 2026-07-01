package br.com.polyanalyzer.domain.resolver;

import br.com.polyanalyzer.domain.model.Feedback;

import java.time.Instant;
import java.util.List;

public interface RecentFeedbacksResolver {

    List<Feedback> recentFeedbacks(int fetchSize, Instant startTime, Instant endTime);

}
