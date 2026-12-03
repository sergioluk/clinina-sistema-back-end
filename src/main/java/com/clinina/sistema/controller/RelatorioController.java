package com.clinina.sistema.controller;

import com.clinina.sistema.dto.relatorio.RelatorioVendasDto;
import com.clinina.sistema.service.RelatorioVendasService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/relatorios")
public class RelatorioController {
    private final RelatorioVendasService service;

    public RelatorioController(RelatorioVendasService service) {
        this.service = service;
    }

    @GetMapping("/vendas")
    public RelatorioVendasDto vendas(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return service.gerar(inicio, fim);
    }
}
