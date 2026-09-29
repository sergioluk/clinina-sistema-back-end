package com.clinina.sistema.dto.agenda.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AgendamentoItemRequestDto(
        @NotNull Long produtoId,
        @NotNull @DecimalMin(value = "0.001") BigDecimal quantidade
) {
}
