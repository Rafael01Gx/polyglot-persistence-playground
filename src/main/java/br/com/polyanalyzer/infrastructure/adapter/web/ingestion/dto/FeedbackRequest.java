package br.com.polyanalyzer.infrastructure.adapter.web.ingestion.dto;

import jakarta.validation.constraints.Size;

public record FeedbackRequest(
        @Size(max = 500, message = "comentário deve ter no máximo 500 caracteres")
        String comment
) {}

