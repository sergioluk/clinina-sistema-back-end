package com.clinina.sistema.dto.agenda.response;

import com.clinina.sistema.model.enums.TipoProduto;

import java.math.BigDecimal;
import java.time.Instant;

public record ProdutoPreferidoAgendaResponseDto(
        Long produtoId,
        String nome,
        TipoProduto tipo,
        BigDecimal preco,
        Long quantidadeCompras,
        Instant ultimaCompra
) {
}
