package com.clinina.sistema.service;

import com.clinina.sistema.dto.agenda.request.TipoAgendamentoRequestDto;
import com.clinina.sistema.dto.agenda.response.TipoAgendamentoResponseDto;
import com.clinina.sistema.model.entity.TipoAgendamento;
import com.clinina.sistema.repository.TipoAgendamentoRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TipoAgendamentoService {

    private final TipoAgendamentoRepository repository;

    public TipoAgendamentoService(TipoAgendamentoRepository repository) {
        this.repository = repository;
    }

    public List<TipoAgendamentoResponseDto> listarAtivos() {
        return repository.findByAtivoTrueOrderByNomeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TipoAgendamentoResponseDto criar(TipoAgendamentoRequestDto dto) {
        String nome = dto.nome().trim();
        if (repository.existsByNomeIgnoreCase(nome)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um tipo de agendamento com este nome");
        }

        TipoAgendamento tipo = new TipoAgendamento();
        tipo.setNome(nome);
        tipo.setFluxo(dto.fluxo());
        tipo.setAtivo(true);
        return toResponse(repository.save(tipo));
    }

    @Transactional
    public TipoAgendamentoResponseDto atualizar(Long id, TipoAgendamentoRequestDto dto) {
        TipoAgendamento tipo = buscar(id);
        String nome = dto.nome().trim();
        if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um tipo de agendamento com este nome");
        }
        tipo.setNome(nome);
        tipo.setFluxo(dto.fluxo());
        return toResponse(tipo);
    }

    @Transactional
    public void desativar(Long id) {
        TipoAgendamento tipo = buscar(id);
        tipo.setAtivo(false);
    }

    private TipoAgendamento buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tipo de agendamento não encontrado"));
    }

    private TipoAgendamentoResponseDto toResponse(TipoAgendamento tipo) {
        return new TipoAgendamentoResponseDto(tipo.getId(), tipo.getNome(), tipo.getFluxo(), tipo.isAtivo());
    }
}
