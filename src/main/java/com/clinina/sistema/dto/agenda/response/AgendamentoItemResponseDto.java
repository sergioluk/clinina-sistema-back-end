package com.clinina.sistema.dto.agenda.response;

import com.clinina.sistema.model.enums.TipoProduto;

import java.math.BigDecimal;

public record AgendamentoItemResponseDto(
        Long produtoId,
        String nome,
        TipoProduto tipo,
        BigDecimal quantidade,
        BigDecimal valorUnitario,
        BigDecimal valorTotal
) {
}
