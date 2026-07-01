package br.com.polyanalyzer.e2e;

import br.com.polyanalyzer.domain.model.Feedback;
import br.com.polyanalyzer.domain.resolver.RecentFeedbacksResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FeedbackWithSentimentsAndTopicsFlowE2ETest {

        @DynamicPropertySource
        static void overrideProps(DynamicPropertyRegistry registry) {
                Containers.INSTANCE.setup(registry);
        }

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private RecentFeedbacksResolver recentFeedbacksResolverFromReadModel;

        @Test
        void givenAnonymousFeedback_whenPosted_thenPipelinePersistsAndClassifies() throws Exception {
                // GIVEN
                String json = "{\"comment\":\"envio de evidência funcionando com sucesso!\"}";

                // WHEN
                mockMvc.perform(post("/feedbacks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json))
                                .andExpect(status().is2xxSuccessful());

                Awaitility.await()
                                .with()
                                .pollInterval(Duration.ofSeconds(1))
                                .atMost(Duration.ofSeconds(15))
                                .until(() -> {
                                        var feedbacks = recentFeedbacksResolverFromReadModel.recentFeedbacks(1, null,
                                                        null);
                                        return feedbacks.size() == 1;
                                });

                // THEN
                List<Feedback> recentFeedbacks = recentFeedbacksResolverFromReadModel.recentFeedbacks(1, null, null);
                assertThat(recentFeedbacks)
                                .as("Número de feedbacks recentes inválido")
                                .hasSize(1)
                                .element(0)
                                .satisfies(this::assertFeedbackIsFullyProcessed)
                                .satisfies(this::assertFeedbackComment)
                                .satisfies(this::assertFeedbackTopics)
                                .satisfies(this::assertFeedbackSentiments);
        }

        private void assertFeedbackIsFullyProcessed(Feedback feedback) {
                assertThat(feedback.processedAt())
                                .as("Feedback não foi processado")
                                .isPresent();

                assertThat(feedback.sentimentsAnalyzedAt())
                                .as("Sentimentos do feedback não foram analisados")
                                .isPresent();

                assertThat(feedback.topicsClassifiedAt())
                                .as("Tópicos do feedback não foram classificados")
                                .isPresent();
        }

        private void assertFeedbackComment(Feedback feedback) {
                assertThat(feedback.comment())
                                .as("Comentário do feedback inválido")
                                .isEqualTo("envio de evidência funcionando com sucesso!");
        }

        private void assertFeedbackTopics(Feedback feedback) {
                assertThat(feedback.topics())
                                .as("Tópicos classificados inválidos")
                                .hasSize(1)
                                .containsExactly("envio_evidencias");
        }

        private void assertFeedbackSentiments(Feedback feedback) {
                assertThat(feedback.sentiments())
                                .as("Sentimentos classificados inválidos")
                                .hasSize(3)
                                .containsAnyOf(
                                                java.util.Map.entry("POSITIVE", new java.math.BigDecimal("33.33")),
                                                java.util.Map.entry("NEGATIVE", new java.math.BigDecimal("0.00")),
                                                java.util.Map.entry("NEUTRAL", new java.math.BigDecimal("66.67")));
        }
}
