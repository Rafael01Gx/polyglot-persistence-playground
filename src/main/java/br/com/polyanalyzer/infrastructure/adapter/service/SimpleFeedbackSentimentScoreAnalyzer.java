package br.com.polyanalyzer.infrastructure.adapter.service;

import br.com.polyanalyzer.domain.model.Feedback;
import br.com.polyanalyzer.domain.service.FeedbackSentimentScoreAnalyzer;

import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SimpleFeedbackSentimentScoreAnalyzer implements FeedbackSentimentScoreAnalyzer {

    public static final String SENTIMENT_RULES_PATH = "sentiment.rules.path";
    public static final String DEFAULT_SENTIMENT_RULES_JSON = "sentiment-rules.json";

    private final ObjectMapper objectMapper;
    private final Map<String, List<String>> rules;

    public SimpleFeedbackSentimentScoreAnalyzer(ObjectMapper objectMapper,
                                                @Value("${" + SENTIMENT_RULES_PATH + ":" + DEFAULT_SENTIMENT_RULES_JSON + "}")
                                                String sentimentRulesJsonPath) {
        this.objectMapper = objectMapper;
        this.rules = loadRules(sentimentRulesJsonPath);
    }

    @Override
    public Map<String, BigDecimal> analyze(@NotNull Feedback feedback) {
        var comment = feedback.comment();

        if (comment == null || comment.isBlank())
            return this.rules.keySet()
                    .stream()
                    .collect(Collectors.toMap(
                            Function.identity(), sentiment -> BigDecimal.ZERO));

        String t = normalize(comment);

        AtomicLong counter = new AtomicLong();

        Map<String, Long> sentimentsCount =
                this.rules.entrySet()
                        .stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                entry -> {
                                    long c = countMatches(t, entry.getValue());
                                    counter.addAndGet(c);
                                    return c;
                                }));

        Map<String, BigDecimal> sentimentScores = new LinkedHashMap<>();
        sentimentsCount.forEach((sentiment, count) -> {
            if (count == 0 || counter.get() == 0) {
                sentimentScores.put(sentiment, BigDecimal.ZERO);
            } else {
                sentimentScores.put(sentiment, BigDecimal.valueOf(count * 100.0 / counter.get()).setScale(2, RoundingMode.HALF_DOWN));
            }
        });
        return sentimentScores;
    }

    private long countMatches(String text, List<String> terms) {
        if (terms == null || terms.isEmpty() || text.isEmpty()) return 0L;
        long count = 0L;
        for (String term : terms) {
            if (term == null || term.isEmpty()) continue;
            int idx = 0;
            while (true) {
                int found = text.indexOf(term, idx);
                if (found == -1) break;
                count++;
                idx = found + term.length();
            }
        }
        return count;
    }

    private Map<String, List<String>> loadRules(String sentimentRulesJsonPath) {
        try {
            Path external = Path.of(sentimentRulesJsonPath);
            if (Files.exists(external)) {
                return toSentimentMap(objectMapper.readValue(Files.readAllBytes(external), new TypeReference<>() {
                }));

            }
            ClassPathResource resource = new ClassPathResource(sentimentRulesJsonPath);
            if (resource.exists()) {
                return toSentimentMap(objectMapper.readValue(resource.getInputStream(), new TypeReference<>() {
                }));
            }
            return toSentimentMap(objectMapper.readValue(sentimentRulesJsonPath, new TypeReference<>() {
            }));
        } catch (IOException ignored) {
            // se ocorrer erro de leitura/parse, tratamos como sem regras
        }
        return Map.of();
    }

    private Map<String, List<String>> toSentimentMap(Map<String, List<String>> raw) {
        Map<String, List<String>> map = new LinkedHashMap<>();
        if (raw == null) return map;
        raw.forEach((k, v) -> {
            try {
                map.put(k.trim(), normalizeAll(v));
            } catch (IllegalArgumentException ignored) {
                // ignorar entradas inválidas
            }
        });
        return map;
    }

    private List<String> normalizeAll(List<String> terms) {
        if (terms == null) return List.of();
        List<String> norm = new ArrayList<>(terms.size());
        for (String term : terms) {
            if (term == null) continue;
            norm.add(normalize(term));
        }
        return norm;
    }

    private String normalize(String s) {
        String lower = s.toLowerCase(Locale.ROOT);
        String n = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return n.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}
