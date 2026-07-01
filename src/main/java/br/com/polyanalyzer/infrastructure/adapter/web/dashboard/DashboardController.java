package br.com.polyanalyzer.infrastructure.adapter.web.dashboard;

import br.com.polyanalyzer.domain.counter.DistinctTopicsCounter;
import br.com.polyanalyzer.domain.counter.FeedbackCounter;
import br.com.polyanalyzer.domain.counter.SentimentScoreCounter;
import br.com.polyanalyzer.domain.model.Feedback;
import br.com.polyanalyzer.domain.resolver.RecentFeedbacksResolver;
import br.com.polyanalyzer.domain.resolver.SentimentDistributionResolver;
import br.com.polyanalyzer.domain.resolver.SentimentTrendsResolver;
import br.com.polyanalyzer.domain.resolver.TopicCountsResolver;
import br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto.DashboardMetricsResponse;
import br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto.FeedbackProcessed;
import br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto.RecentFeedbackResponse;
import br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto.SentimentDistributionResponse;
import br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto.TopicCountResponse;
import br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto.TrendResponse;
import org.springframework.context.event.EventListener;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/dashboard")
@Transactional(readOnly = true)
public class DashboardController {

    private final SseClientRegistry registry;
    private final FeedbackCounter feedbackCounter;
    private final RecentFeedbacksResolver recentFeedbacksResolver;
    private final SentimentTrendsResolver sentimentTrendsResolver;
    private final SentimentDistributionResolver sentimentDistributionResolver;
    private final SentimentScoreCounter sentimentScoreCounter;
    private final TopicCountsResolver topicCountsResolver;
    private final DistinctTopicsCounter distinctTopicsCounter;

    public DashboardController(
            SseClientRegistry registry,
            FeedbackCounter feedbackCounter,
            SentimentScoreCounter sentimentScoreCounter,
            DistinctTopicsCounter distinctTopicsCounter,
            RecentFeedbacksResolver recentFeedbacksResolver,
            SentimentTrendsResolver sentimentTrendsResolver,
            SentimentDistributionResolver sentimentDistributionResolver,
            TopicCountsResolver topicCountsResolver) {
        this.registry = registry;
        this.feedbackCounter = feedbackCounter;
        this.recentFeedbacksResolver = recentFeedbacksResolver;
        this.sentimentTrendsResolver = sentimentTrendsResolver;
        this.sentimentDistributionResolver = sentimentDistributionResolver;
        this.sentimentScoreCounter = sentimentScoreCounter;
        this.topicCountsResolver = topicCountsResolver;
        this.distinctTopicsCounter = distinctTopicsCounter;
    }

    private static Map<String, Object> convertToMap(Feedback feedback) {
        return Map.<String, Object>of(
                "id", feedback.id(),
                "comment", feedback.comment(),
                "sentiments", feedback.sentiments(),
                "topics", feedback.topics(),
                "submittedAt", feedback.submittedAt(),
                "sentimentsAnalyzedAt", feedback.sentimentsAnalyzedAt().orElse(null),
                "topicsClassifiedAt", feedback.topicsClassifiedAt().orElse(null),
                "processedAt", feedback.processedAt().orElse(null)
        );
    }

    @EventListener
    public void notifyFeedbackProcessed(FeedbackProcessed feedbackProcessed) {
        var feedback = feedbackProcessed.feedback();
        SseEmitter.SseEventBuilder event = SseEmitter.event()
                .name("feedback-processed")
                .data(convertToMap(feedback));
        registry.broadcast(event);
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return registry.register();
    }


    @GetMapping("/metrics")
    public DashboardMetricsResponse metrics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endTime) {
        return new DashboardMetricsResponse(
                feedbackCounter.feedbackCount(startTime, endTime),
                distinctTopicsCounter.distinctTopicCount(startTime, endTime),
                sentimentScoreCounter.avgSentimentScore(startTime, endTime));
    }

    @GetMapping("/sentiments")
    public SentimentDistributionResponse sentiments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endTime) {
        var distribution = sentimentDistributionResolver.sentimentDistribution(startTime, endTime);
        return new SentimentDistributionResponse(
                distribution.stream()
                        .map(score -> Map.of(
                                "sentiment", score.sentiment(),
                                "avgPercentage", score.avgPercentage()))
                        .collect(Collectors.toList()));
    }

    @GetMapping("/topics")
    public TopicCountResponse topics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endTime) {
        return new TopicCountResponse(
                topicCountsResolver.topicCounts(startTime, endTime)
                        .stream()
                        .<Map<String, ?>>map(topicCount -> Map.of(
                                "topic", topicCount.topic(),
                                "count", topicCount.count()))
                        .toList());
    }

    @GetMapping("/recent")
    public RecentFeedbackResponse recent(
            @RequestParam(name = "size", required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endTime) {
        return new RecentFeedbackResponse(
                recentFeedbacksResolver.recentFeedbacks(size, startTime, endTime).stream()
                        .map(DashboardController::convertToMap)
                        .toList());
    }

    @GetMapping("/trends")
    public TrendResponse trends(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endTime) {
        var trends = sentimentTrendsResolver.sentimentTrends(startTime, endTime);
        return new TrendResponse(
                trends.stream()
                        .<Map<String, ?>>map(trend -> Map.of(
                                "datetime", trend.datetime(),
                                "sentiment", trend.sentiment(),
                                "avgPercentage", trend.avgPercentage()))
                        .toList());
    }
}
