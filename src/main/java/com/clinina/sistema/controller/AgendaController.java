package com.clinina.sistema.controller;

import com.clinina.sistema.dto.agenda.request.*;
import com.clinina.sistema.dto.agenda.response.AgendamentoCalendarioResponseDto;
import com.clinina.sistema.dto.agenda.response.AgendamentoResponseDto;
import com.clinina.sistema.dto.agenda.response.AnimalAgendamentoResponseDto;
import com.clinina.sistema.dto.agenda.response.ProdutoPreferidoAgendaResponseDto;
import com.clinina.sistema.dto.agenda.response.LocalizarClienteResponseDto;
import com.clinina.sistema.service.AgendaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/agenda")
public class AgendaController {

    private final AgendaService agendaService;

    public AgendaController(AgendaService agendaService) {
        this.agendaService = agendaService;
    }

    @GetMapping("/buscar")
    public List<LocalizarClienteResponseDto> localizarCliente(
            @ModelAttribute LocalizarClienteRequestDto dto
    ) {
        return agendaService.localizarCliente(dto);
    }

    @GetMapping("/animais/{animalId}")
    public AnimalAgendamentoResponseDto buscarAnimal(@PathVariable Long animalId) {
        return agendaService.buscarAnimalParaAgendamento(animalId);
    }

    @GetMapping("/clientes/{clienteId}/produtos-preferidos")
    public List<ProdutoPreferidoAgendaResponseDto> listarProdutosPreferidos(@PathVariable Long clienteId) {
        return agendaService.listarProdutosPreferidos(clienteId);
    }

    @GetMapping("/agendamentos")
    public List<AgendamentoCalendarioResponseDto> listarAgendamentos(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fim,
            @RequestParam(required = false) Long funcionarioId
    ) {
        return agendaService.listar(inicio, fim, funcionarioId);
    }

    @GetMapping("/agendamentos/{id}")
    public AgendamentoResponseDto buscarAgendamento(@PathVariable Long id) {
        return agendaService.buscarPorId(id);
    }

    @PostMapping("/agendamentos")
    public ResponseEntity<AgendamentoResponseDto> criarAgendamento(
            @RequestBody @Valid AgendamentoCreateRequestDto dto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(agendaService.criar(dto));
    }

    @PutMapping("/agendamentos/{id}")
    public AgendamentoResponseDto atualizarAgendamento(
            @PathVariable Long id,
            @RequestBody @Valid AgendamentoCreateRequestDto dto
    ) {
        return agendaService.atualizar(id, dto);
    }

    @PatchMapping("/agendamentos/{id}/status")
    public AgendamentoResponseDto alterarStatus(
            @PathVariable Long id,
            @RequestBody @Valid AgendamentoStatusUpdateRequestDto dto
    ) {
        return agendaService.alterarStatus(id, dto);
    }

    @PostMapping("/agendamentos/{id}/iniciar")
    public AgendamentoResponseDto iniciar(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid IniciarAgendamentoRequestDto dto
    ) {
        return agendaService.iniciar(id, dto);
    }
}
