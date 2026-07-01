package br.com.polyanalyzer.topics;

import br.com.polyanalyzer.domain.model.Feedback;
import br.com.polyanalyzer.infrastructure.adapter.service.SimpleFeedbackTopicClassifier;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleTopicClassifierTest {

    @Test
    void shouldLoadTopicsFromFileAndClassify() {
        // GIVEN
        String topicsConfig = """
                [
                  {
                    "id": "desempenho",
                    "nome": "Desempenho do App",
                    "descricao": "Velocidade, estabilidade e desempenho geral do aplicativo",
                    "palavrasChave": [
                      "desempenho",
                      "velocidade",
                      "load",
                      "carga",
                      "performance",
                      "lento"
                    ]
                  },
                  {
                    "id": "geral",
                    "nome": "Geral",
                    "descricao": "Geral do aplicativo",
                    "palavrasChave": [
                      "app"
                    ]
                  }
                ]
                """;
        var service = new SimpleFeedbackTopicClassifier(new ObjectMapper(), topicsConfig);
        // WHEN
        Set<String> result = service.topicsOf(Feedback.feedbackOf("O app está muito ruim e lento"));

        // THEN
        assertThat(result)
                .containsAll(
                        List.of("geral", "desempenho")
                );
    }

    @Test
    void shouldReturnGeralWhenNoFile() {
        // GIVEN
        var service = new SimpleFeedbackTopicClassifier(new ObjectMapper(), "[]");

        // WHEN
        Set<String> result = service.topicsOf(Feedback.feedbackOf("qualquer comentário"));

        // THEN
        assertThat(result).hasSize(1).containsExactly("geral");
    }
}

