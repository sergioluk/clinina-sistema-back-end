package com.clinina.sistema.service;

import com.clinina.sistema.model.entity.*;
import com.clinina.sistema.model.enums.StatusPagamento;
import com.clinina.sistema.model.enums.TipoProduto;
import com.clinina.sistema.model.enums.VendaStatus;
import com.clinina.sistema.repository.VendaItemRepository;
import com.clinina.sistema.repository.VendaPagamentoRepository;
import com.clinina.sistema.repository.VendaRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RelatorioVendasServiceTest {
    private final VendaRepository vendas = mock(VendaRepository.class);
    private final VendaItemRepository itens = mock(VendaItemRepository.class);
    private final VendaPagamentoRepository pagamentos = mock(VendaPagamentoRepository.class);
    private final RelatorioVendasService service = new RelatorioVendasService(vendas, itens, pagamentos);

    @Test
    void calculaVendaParcialSemConfundirTotalVendidoComPagamento() {
        Venda venda = new Venda();
        venda.setId(12L);
        venda.setStatus(VendaStatus.PARCIAL);
        venda.setDataHoraVenda(Instant.parse("2026-11-30T14:00:00Z"));
        venda.setValorBruto(new BigDecimal("120.00"));
        venda.setValorDesconto(new BigDecimal("20.00"));
        venda.setValorTotal(new BigDecimal("100.00"));
        when(vendas.findByDataHoraVendaGreaterThanEqualAndDataHoraVendaLessThanAndStatusInOrderByDataHoraVendaDesc(
                any(), any(), anyList())).thenReturn(List.of(venda));

        Produto produto = new Produto();
        produto.setTipo(TipoProduto.SERVICO);
        VendaItem item = new VendaItem();
        item.setId(31L);
        item.setVenda(venda);
        item.setProduto(produto);
        item.setDescricao("Banho");
        item.setQuantidade(BigDecimal.ONE);
        item.setValorUnitario(new BigDecimal("120.00"));
        item.setValorDesconto(new BigDecimal("20.00"));
        item.setValorTotal(new BigDecimal("100.00"));
        when(itens.buscarPorVendas(List.of(12L))).thenReturn(List.of(item));

        FormaRecebimento forma = new FormaRecebimento();
        forma.setNome("Pix");
        VendaPagamento pagamento = new VendaPagamento();
        pagamento.setVenda(venda);
        pagamento.setFormaRecebimento(forma);
        pagamento.setStatus(StatusPagamento.PAGO);
        pagamento.setValor(new BigDecimal("40.00"));
        when(pagamentos.buscarPagosPorVendas(List.of(12L))).thenReturn(List.of(pagamento));

        var relatorio = service.gerar(LocalDate.parse("2026-11-29"), LocalDate.parse("2026-11-30"));
        assertEquals(new BigDecimal("100.00"), relatorio.resumo().totalVendido());
        assertEquals(new BigDecimal("40.00"), relatorio.resumo().totalRegistradoEmPagamentos());
        assertEquals(new BigDecimal("20.00"), relatorio.resumo().descontos());
        assertEquals(2, relatorio.porDia().size());
        assertEquals(0, relatorio.porDia().getFirst().quantidadeVendas());
        assertEquals(new BigDecimal("100.00"), relatorio.porTipo().getFirst().totalVendido());
        assertEquals("Banho", relatorio.itensDetalhados().getFirst().descricao());
        assertEquals(12L, relatorio.itensDetalhados().getFirst().vendaId());
        assertEquals(new BigDecimal("20.00"), relatorio.itensDetalhados().getFirst().desconto());
    }

    @Test
    void periodoSemVendasRetornaTotaisZerados() {
        when(vendas.findByDataHoraVendaGreaterThanEqualAndDataHoraVendaLessThanAndStatusInOrderByDataHoraVendaDesc(
                any(), any(), anyList())).thenReturn(List.of());
        var relatorio = service.gerar(LocalDate.parse("2026-11-30"), LocalDate.parse("2026-11-30"));
        assertEquals(0, relatorio.resumo().quantidadeVendas());
        assertEquals(BigDecimal.ZERO, relatorio.resumo().totalVendido());
        assertTrue(relatorio.itens().isEmpty());
        assertTrue(relatorio.itensDetalhados().isEmpty());
        verifyNoInteractions(itens, pagamentos);
    }
}
