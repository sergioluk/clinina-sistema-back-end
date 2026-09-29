package com.clinina.sistema.dto.agenda.response;

import com.clinina.sistema.model.enums.StatusAgendamento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AgendamentoResponseDto(
        Long id,
        AnimalAgendamentoResponseDto animal,
        TipoAgendamentoResponseDto tipoAgendamento,
        Long funcionarioId,
        String funcionarioNome,
        Instant inicio,
        Instant fim,
        Integer duracaoMinutos,
        StatusAgendamento status,
        String observacoes,
        List<AgendamentoItemResponseDto> itens,
        BigDecimal valorTotal,
        Long vendaId,
        BigDecimal saldoDevedorTutor,
        AtendimentoBanhoTosaResponseDto banhoTosa
) {
}
