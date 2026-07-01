package br.com.polyanalyzer.sentiment;

import br.com.polyanalyzer.infrastructure.adapter.service.SimpleFeedbackSentimentScoreAnalyzer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Collections;

import static br.com.polyanalyzer.domain.model.Feedback.feedbackOf;
import static org.assertj.core.api.Assertions.assertThat;

class SimpleFeedbackWithSentimentsAndTopicsSentimentScoreScoreAnalyzerTest {

    private final ObjectMapper mapper = new ObjectMapper();

    SimpleFeedbackSentimentScoreAnalyzer analyzer;

    @BeforeEach
    void beforeEach() {
        analyzer = new SimpleFeedbackSentimentScoreAnalyzer(mapper, """
                {
                  "POSITIVE": [
                    "ótimo",
                    "excelente",
                    "fácil",
                    "funciona bem",
                    "rápido",
                    "gostei",
                    "sucesso",
                    "intuitivo",
                    "satisfatório",
                    "bom"
                  ],
                  "NEGATIVE": [
                    "lento",
                    "lenta",
                    "trava",
                    "travou",
                    "travado",
                    "travando",
                    "demora",
                    "demorou",
                    "demorando",
                    "bug",
                    "ruim",
                    "horrível",
                    "horroroso",
                    "confuso",
                    "confusa",
                    "difícil",
                    "dificílimo",
                    "não funciona",
                    "falha",
                    "falhou",
                    "péssimo",
                    "péssima",
                    "erro"
                  ],
                  "NEUTRAL": [
                    "ok",
                    "regular",
                    "razoável",
                    "normal",
                    "adequado",
                    "adequada",
                    "funciona",
                    "funcionando",
                    "aceitável"
                  ]
                }
                """);
    }

    @ParameterizedTest
    @CsvSource({
            "'Quando não há termos positivos nem negativos','Tudo certo, ok e normal',100.00,0.00,0.00",
            "'Quando só há termos negativos','ruim travou falha erro',0.00,100.00,0.00",
            "'Quando só há termos positivos','ótimo excelente bom',0.00,0.00,100.00",
    })
    @DisplayName("Deve analisar corretamente o sentimento do feedback")
    void shouldAnalyze(String scenario, String text, BigDecimal expectedNeutral, BigDecimal expectedNegative, BigDecimal expectedPositive) {

        // WHEN
        var result = analyzer.analyze(feedbackOf(text));

        // THEN
        assertThat(result)
                .isNotNull()
                .satisfies(sentiments -> {
                    assertThat(sentiments.get("NEUTRAL"))
                            .satisfies(score -> {
                                assertThat(score)
                                        .as("" + scenario + " deve retornar " + expectedNeutral + " para o sentimento NEUTRAL")
                                        .isEqualByComparingTo(expectedNeutral);
                            });

                    assertThat(sentiments.get("POSITIVE"))
                            .satisfies(score -> {
                                assertThat(score)
                                        .as("" + scenario + " deve retornar " + expectedPositive + " para o sentimento POSITIVE")
                                        .isEqualByComparingTo(expectedPositive);
                            });

                    assertThat(sentiments.get("NEGATIVE"))
                            .satisfies(score -> {
                                assertThat(score)
                                        .as("" + scenario + " deve retornar " + expectedNegative + " para o sentimento NEGATIVE")
                                        .isEqualByComparingTo(expectedNegative);
                            });

                });
    }

    @Test
    void shouldReturnProportionalCountsForMixed() {
        // GIVEN
        String negs = String.join(" ", Collections.nCopies(6, "ruim"));
        String poss = String.join(" ", Collections.nCopies(2, "bom"));
        var text = negs + " " + poss;
        var expectedNeutral = "0.00";
        var expectedNegative = "75.00";
        var expectedPositive = "25.00";

        // WHEN
        var result = analyzer.analyze(feedbackOf(text));

        // THEN
        assertThat(result)
                .isNotNull()
                .satisfies(sentiments -> {
                    assertThat(sentiments.get("NEUTRAL"))
                            .satisfies(score -> {
                                assertThat(score)
                                        .as("Quando há tanto termos positivos e negativos deve retornar " + expectedNeutral + " para o sentimento NEUTRAL")
                                        .isEqualByComparingTo(expectedNeutral);
                            });

                    assertThat(sentiments.get("POSITIVE"))
                            .satisfies(score -> {
                                assertThat(score)
                                        .as("Quando há tanto termos positivos e negativos deve retornar " + expectedPositive + " para o sentimento POSITIVE")
                                        .isEqualByComparingTo(expectedPositive);
                            });

                    assertThat(sentiments.get("NEGATIVE"))
                            .satisfies(score -> {
                                assertThat(score)
                                        .as("Quando há tanto termos positivos e negativos deve retornar " + expectedNegative + " para o sentimento NEGATIVE")
                                        .isEqualByComparingTo(expectedNegative);
                            });

                });

    }
}
