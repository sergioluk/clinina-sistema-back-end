package com.clinina.sistema.dto.agenda.response;

import com.clinina.sistema.model.enums.FluxoAgendamento;

public record TipoAgendamentoResponseDto(
        Long id,
        String nome,
        FluxoAgendamento fluxo,
        boolean ativo
) {
}
