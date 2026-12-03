package com.clinina.sistema.service;

import com.clinina.sistema.dto.relatorio.RelatorioVendasDto;
import com.clinina.sistema.model.entity.Venda;
import com.clinina.sistema.model.entity.VendaItem;
import com.clinina.sistema.model.entity.VendaPagamento;
import com.clinina.sistema.model.enums.VendaStatus;
import com.clinina.sistema.repository.VendaItemRepository;
import com.clinina.sistema.repository.VendaPagamentoRepository;
import com.clinina.sistema.repository.VendaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class RelatorioVendasService {
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private final VendaRepository vendas;
    private final VendaItemRepository itens;
    private final VendaPagamentoRepository pagamentos;

    public RelatorioVendasService(VendaRepository vendas, VendaItemRepository itens,
                                  VendaPagamentoRepository pagamentos) {
        this.vendas = vendas;
        this.itens = itens;
        this.pagamentos = pagamentos;
    }

    @Transactional(readOnly = true)
    public RelatorioVendasDto gerar(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null || fim.isBefore(inicio) || fim.isAfter(inicio.plusDays(365))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um período válido de até 366 dias");
        }

        List<Venda> vendasDoPeriodo = vendas
                .findByDataHoraVendaGreaterThanEqualAndDataHoraVendaLessThanAndStatusInOrderByDataHoraVendaDesc(
                        inicio.atStartOfDay(FUSO).toInstant(),
                        fim.plusDays(1).atStartOfDay(FUSO).toInstant(),
                        List.of(VendaStatus.FINALIZADA, VendaStatus.PARCIAL));

        List<Long> ids = vendasDoPeriodo.stream().map(Venda::getId).toList();
        Map<Long, Venda> vendasPorId = new HashMap<>();
        vendasDoPeriodo.forEach(venda -> vendasPorId.put(venda.getId(), venda));
        List<VendaItem> itensDoPeriodo = ids.isEmpty() ? List.of() : itens.buscarPorVendas(ids);
        List<VendaPagamento> pagamentosDoPeriodo = ids.isEmpty() ? List.of() : pagamentos.buscarPagosPorVendas(ids);

        Map<LocalDate, DiaAcumulado> dias = new TreeMap<>();
        for (LocalDate dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
            dias.put(dia, new DiaAcumulado());
        }
        Map<String, BigDecimal> tipos = new TreeMap<>();
        Map<String, BigDecimal> formas = new TreeMap<>();
        Map<ItemChave, ItemAcumulado> produtos = new HashMap<>();
        Map<Long, List<String>> nomesPorVenda = new HashMap<>();
        Map<Long, BigDecimal> pagoPorVenda = new HashMap<>();

        BigDecimal bruto = BigDecimal.ZERO;
        BigDecimal descontos = BigDecimal.ZERO;
        BigDecimal vendido = BigDecimal.ZERO;
        BigDecimal registrado = BigDecimal.ZERO;

        for (Venda venda : vendasDoPeriodo) {
            LocalDate dia = venda.getDataHoraVenda().atZone(FUSO).toLocalDate();
            DiaAcumulado acumulado = dias.get(dia);
            acumulado.quantidade++;
            acumulado.total = acumulado.total.add(venda.getValorTotal());
            bruto = bruto.add(venda.getValorBruto());
            descontos = descontos.add(venda.getValorDesconto());
            vendido = vendido.add(venda.getValorTotal());
        }

        for (VendaItem item : itensDoPeriodo) {
            String tipo = item.getProduto() == null || item.getProduto().getTipo() == null
                    ? "OUTROS" : item.getProduto().getTipo().name();
            tipos.merge(tipo, item.getValorTotal(), BigDecimal::add);
            ItemChave chave = new ItemChave(item.getDescricao(), tipo);
            ItemAcumulado acumulado = produtos.computeIfAbsent(chave, ignored -> new ItemAcumulado());
            acumulado.quantidade = acumulado.quantidade.add(item.getQuantidade());
            acumulado.total = acumulado.total.add(item.getValorTotal());
            nomesPorVenda.computeIfAbsent(item.getVenda().getId(), ignored -> new ArrayList<>())
                    .add(item.getDescricao());
        }

        for (VendaPagamento pagamento : pagamentosDoPeriodo) {
            registrado = registrado.add(pagamento.getValor());
            pagoPorVenda.merge(pagamento.getVenda().getId(), pagamento.getValor(), BigDecimal::add);
            formas.merge(pagamento.getFormaRecebimento().getNome(), pagamento.getValor(), BigDecimal::add);
        }

        List<RelatorioVendasDto.PorDia> porDia = dias.entrySet().stream()
                .map(entry -> new RelatorioVendasDto.PorDia(entry.getKey(), entry.getValue().quantidade,
                        entry.getValue().total)).toList();
        List<RelatorioVendasDto.PorTipo> porTipo = tipos.entrySet().stream()
                .map(entry -> new RelatorioVendasDto.PorTipo(entry.getKey(), entry.getValue())).toList();
        List<RelatorioVendasDto.PorForma> porForma = formas.entrySet().stream()
                .map(entry -> new RelatorioVendasDto.PorForma(entry.getKey(), entry.getValue())).toList();
        List<RelatorioVendasDto.ItemVendido> itensVendidos = produtos.entrySet().stream()
                .map(entry -> new RelatorioVendasDto.ItemVendido(entry.getKey().descricao,
                        entry.getKey().tipo, entry.getValue().quantidade, entry.getValue().total))
                .sorted((a, b) -> b.totalVendido().compareTo(a.totalVendido())).toList();
        List<RelatorioVendasDto.ItemDetalhado> itensDetalhados = itensDoPeriodo.stream()
                .map(item -> {
                    Venda venda = vendasPorId.get(item.getVenda().getId());
                    String tipo = item.getProduto() == null || item.getProduto().getTipo() == null
                            ? "OUTROS" : item.getProduto().getTipo().name();
                    return new RelatorioVendasDto.ItemDetalhado(item.getId(), venda.getId(),
                            venda.getDataHoraVenda(),
                            venda.getCliente() == null ? "Consumidor não informado" : venda.getCliente().getNomeCompleto(),
                            item.getDescricao(), tipo, item.getQuantidade(), item.getValorUnitario(),
                            item.getValorDesconto(), item.getValorTotal());
                })
                .sorted((a, b) -> {
                    int porData = b.dataHora().compareTo(a.dataHora());
                    return porData != 0 ? porData : b.vendaId().compareTo(a.vendaId());
                }).toList();
        List<RelatorioVendasDto.VendaLinha> linhas = vendasDoPeriodo.stream()
                .map(venda -> new RelatorioVendasDto.VendaLinha(venda.getId(), venda.getDataHoraVenda(),
                        venda.getCliente() == null ? "Consumidor não informado" : venda.getCliente().getNomeCompleto(),
                        venda.getStatus(), venda.getValorTotal(),
                        pagoPorVenda.getOrDefault(venda.getId(), BigDecimal.ZERO),
                        nomesPorVenda.getOrDefault(venda.getId(), List.of())))
                .toList();
        BigDecimal ticketMedio = vendasDoPeriodo.isEmpty() ? BigDecimal.ZERO
                : vendido.divide(BigDecimal.valueOf(vendasDoPeriodo.size()), 2, RoundingMode.HALF_UP);

        return new RelatorioVendasDto(inicio, fim,
                new RelatorioVendasDto.Resumo(vendasDoPeriodo.size(), bruto, descontos, vendido,
                        registrado, ticketMedio), porDia, porTipo, porForma, itensVendidos, itensDetalhados, linhas);
    }

    private record ItemChave(String descricao, String tipo) {}
    private static class DiaAcumulado {
        long quantidade;
        BigDecimal total = BigDecimal.ZERO;
    }
    private static class ItemAcumulado {
        BigDecimal quantidade = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
    }
}
