package com.clinina.sistema.dto.agenda.request;

import com.clinina.sistema.model.enums.FluxoAgendamento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TipoAgendamentoRequestDto(
        @NotBlank @Size(max = 100) String nome,
        @NotNull FluxoAgendamento fluxo
) {
}
