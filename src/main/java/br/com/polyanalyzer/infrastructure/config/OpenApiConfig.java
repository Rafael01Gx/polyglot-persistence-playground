package br.com.polyanalyzer.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI api() {
        return new OpenAPI()
                .info(new Info()
                        .title("Poly Analyzer API")
                        .description("API para ingestão e análise de feedbacks (sentimentos, tópicos) e SSE para dashboard.")
                        .version("0.0.1"));
    }
}
