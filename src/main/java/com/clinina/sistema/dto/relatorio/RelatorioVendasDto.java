package com.clinina.sistema.dto.relatorio;

import com.clinina.sistema.model.enums.VendaStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record RelatorioVendasDto(
        LocalDate inicio,
        LocalDate fim,
        Resumo resumo,
        List<PorDia> porDia,
        List<PorTipo> porTipo,
        List<PorForma> porForma,
        List<ItemVendido> itens,
        List<ItemDetalhado> itensDetalhados,
        List<VendaLinha> vendas
) {
    public record Resumo(long quantidadeVendas, BigDecimal totalBruto, BigDecimal descontos,
                         BigDecimal totalVendido, BigDecimal totalRegistradoEmPagamentos,
                         BigDecimal ticketMedio) {}
    public record PorDia(LocalDate dia, long quantidadeVendas, BigDecimal totalVendido) {}
    public record PorTipo(String tipo, BigDecimal totalVendido) {}
    public record PorForma(String forma, BigDecimal totalRegistrado) {}
    public record ItemVendido(String descricao, String tipo, BigDecimal quantidade, BigDecimal totalVendido) {}
    public record ItemDetalhado(Long id, Long vendaId, Instant dataHora, String cliente,
                                String descricao, String tipo, BigDecimal quantidade,
                                BigDecimal valorUnitario, BigDecimal desconto, BigDecimal valorTotal) {}
    public record VendaLinha(Long id, Instant dataHora, String cliente, VendaStatus status,
                             BigDecimal totalVendido, BigDecimal totalRegistradoEmPagamentos,
                             List<String> itens) {}
}
