package com.clinina.sistema.controller;

import com.clinina.sistema.dto.agenda.request.TipoAgendamentoRequestDto;
import com.clinina.sistema.dto.agenda.response.TipoAgendamentoResponseDto;
import com.clinina.sistema.service.TipoAgendamentoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/agenda/tipos-agendamento")
public class TipoAgendamentoController {

    private final TipoAgendamentoService service;

    public TipoAgendamentoController(TipoAgendamentoService service) {
        this.service = service;
    }

    @GetMapping
    public List<TipoAgendamentoResponseDto> listarAtivos() {
        return service.listarAtivos();
    }

    @PostMapping
    public ResponseEntity<TipoAgendamentoResponseDto> criar(@RequestBody @Valid TipoAgendamentoRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    public TipoAgendamentoResponseDto atualizar(
            @PathVariable Long id,
            @RequestBody @Valid TipoAgendamentoRequestDto dto
    ) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        service.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
