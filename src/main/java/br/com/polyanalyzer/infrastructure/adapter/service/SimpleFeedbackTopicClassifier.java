package br.com.polyanalyzer.infrastructure.adapter.service;

import br.com.polyanalyzer.domain.model.Feedback;
import br.com.polyanalyzer.domain.service.FeedbackTopicClassifier;

import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

// Serviço de domínio para classificação de tópicos (foco em apps/chats)
@Component
public class SimpleFeedbackTopicClassifier implements FeedbackTopicClassifier {

    public static final String TOPICS_JSON_PATH = "topics.json.path";
    public static final String DEFAULT_TOPICS_JSON = "topics.json";
    private List<TopicDef> topics;
    private final ObjectMapper objectMapper;

    public SimpleFeedbackTopicClassifier(ObjectMapper objectMapper,
                                         @Value("${" + TOPICS_JSON_PATH + ":" + DEFAULT_TOPICS_JSON + "}")
                                         String topicsConfig) {
        this.objectMapper = objectMapper;
        this.topics = loadTopicsFromFile(topicsConfig);
    }

    @Override
    public Set<String> topicsOf(@NotNull Feedback feedback) {
        var text = feedback.comment();
        if (text == null || text.isBlank()) return Set.of("geral");

        String t = normalize(text);
        Set<String> found = new LinkedHashSet<>();

        for (TopicDef td : topics) {
            for (String kw : td.palavrasChave) {
                if (t.contains(kw)) {
                    found.add(td.id);
                    break;
                }
            }
        }

        if (found.isEmpty()) found.add("geral");
        return Collections.unmodifiableSet(found);
    }

    private List<TopicDef> loadTopicsFromFile(String topicsConfig) {
        try {
            Path p = Path.of(topicsConfig);
            if (Files.exists(p)) {
                byte[] bytes = Files.readAllBytes(p);
                return getTopicDefs(bytes);
            }
            ClassPathResource resource = new ClassPathResource(topicsConfig);
            if (resource.exists()) {
                return getTopicDefs(resource.getInputStream());
            }
            return getTopicDefs(topicsConfig.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // se ocorrer erro de leitura/parse, tratamos como sem tópicos
        }
        // Se não houver arquivo ou estiver inválido, retorna lista vazia — classifyAll converterá para 'geral'.
        return Collections.emptyList();
    }

    private List<TopicDef> getTopicDefs(InputStream inputStream) throws IOException {
        List<TopicJson> raw = objectMapper.readValue(inputStream, new TypeReference<>() {
        });
        return getTopicDefs(raw);
    }

    private List<TopicDef> getTopicDefs(byte[] bytes) throws IOException {
        List<TopicJson> raw = objectMapper.readValue(bytes, new TypeReference<>() {
        });
        return getTopicDefs(raw);
    }

    private List<TopicDef> getTopicDefs(List<TopicJson> raw) {
        List<TopicDef> normalized = new ArrayList<>();
        for (TopicJson tj : raw) {
            if (tj == null
                    || tj.palavrasChave == null
                    || tj.palavrasChave.isEmpty()) {
                continue; // ignorar entradas inválidas
            }
            List<String> kws = new ArrayList<>();
            for (String k : tj.palavrasChave) {
                if (k == null) continue;
                kws.add(normalize(k));
            }
            String id = tj.id != null ? tj.id : (tj.nome != null ? tj.nome.toLowerCase(Locale.ROOT) : UUID.randomUUID().toString());
            normalized.add(new TopicDef(id, tj.nome, tj.descricao, Collections.unmodifiableList(kws)));
        }
        return Collections.unmodifiableList(normalized);
    }

    private String normalize(String s) {
        String lower = s.toLowerCase(Locale.ROOT);
        String n = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return n.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private record TopicDef(String id, String nome, String descricao, List<String> palavrasChave) {

    }

    // mapeamento para leitura do JSON
    private static class TopicJson {
        public String id;
        public String nome;
        public String descricao;
        public List<String> palavrasChave;
    }
}
