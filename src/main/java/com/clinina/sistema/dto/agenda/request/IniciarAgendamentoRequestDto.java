package com.clinina.sistema.dto.agenda.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record IniciarAgendamentoRequestDto(
        @NotNull Long caixaId,
        @Valid AtendimentoBanhoTosaRequestDto banhoTosa
) {
}
