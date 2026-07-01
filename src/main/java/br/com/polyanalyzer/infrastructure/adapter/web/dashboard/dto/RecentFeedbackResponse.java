package br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto;

import java.util.List;
import java.util.Map;

public record RecentFeedbackResponse(
    List<Map<String, Object>> data
) {}