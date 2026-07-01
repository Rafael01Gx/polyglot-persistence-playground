package br.com.polyanalyzer.infrastructure.adapter.web.dashboard.dto;

import java.time.Instant;
import java.util.Optional;

/**
 * Encapsula os parâmetros de filtro temporal para consultas do dashboard.
 * Permite filtrar dados por período de tempo através de startTime e endTime.
 */
public record TimeFilterParams(
        Instant startTime,
        Instant endTime) {
    /**
     * Cria instância com validação de que startTime deve ser anterior a endTime
     */
    public TimeFilterParams {
        if (startTime != null && endTime != null && startTime.isAfter(endTime)) {
            throw new IllegalArgumentException("startTime deve ser anterior a endTime");
        }
    }

    /**
     * Verifica se há filtro temporal ativo
     */
    public boolean hasFilter() {
        return startTime != null || endTime != null;
    }

    /**
     * Retorna startTime como Optional
     */
    public Optional<Instant> getStartTime() {
        return Optional.ofNullable(startTime);
    }

    /**
     * Retorna endTime como Optional
     */
    public Optional<Instant> getEndTime() {
        return Optional.ofNullable(endTime);
    }

    /**
     * Cria instância sem filtros
     */
    public static TimeFilterParams noFilter() {
        return new TimeFilterParams(null, null);
    }
}
