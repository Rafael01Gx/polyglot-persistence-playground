package br.com.polyanalyzer.domain.model;

import java.math.BigDecimal;

public record SentimentTrends(String datetime,
                              String sentiment,
                              BigDecimal avgPercentage) {
}
