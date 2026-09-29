package com.clinina.sistema.dto.agenda.request;

import com.clinina.sistema.model.enums.StatusAgendamento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public record AgendamentoCreateRequestDto(
        @NotNull Long animalId,
        @NotNull Long tipoAgendamentoId,
        @NotNull Long funcionarioId,
        @NotNull Instant inicio,
        @NotNull @Min(5) @Max(1440) Integer duracaoMinutos,
        @NotNull StatusAgendamento status,
        @Size(max = 4000) String observacoes,
        @Valid List<AgendamentoItemRequestDto> itens
) {
}
