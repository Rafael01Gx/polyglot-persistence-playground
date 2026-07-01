package br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto;

import java.math.BigDecimal;

public record DashboardMetricsResponse(
    long totalFeedbacks,
    long distinctTopics,
    BigDecimal avgSentimentPercentage
) {}