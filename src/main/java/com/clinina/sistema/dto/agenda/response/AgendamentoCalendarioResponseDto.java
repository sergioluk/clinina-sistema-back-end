package com.clinina.sistema.dto.agenda.response;

import com.clinina.sistema.model.enums.StatusAgendamento;

import java.time.Instant;

public record AgendamentoCalendarioResponseDto(
        Long id,
        String animalNome,
        String tutorNome,
        String tipoAgendamento,
        Long funcionarioId,
        String funcionarioNome,
        Instant inicio,
        Instant fim,
        StatusAgendamento status
) {
}
