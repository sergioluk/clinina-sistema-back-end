package com.clinina.sistema.dto.agenda.request;

import com.clinina.sistema.model.enums.StatusAgendamento;
import jakarta.validation.constraints.NotNull;

public record AgendamentoStatusUpdateRequestDto(
        @NotNull StatusAgendamento status
) {
}
