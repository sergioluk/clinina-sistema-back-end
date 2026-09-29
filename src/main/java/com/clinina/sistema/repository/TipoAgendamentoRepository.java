package com.clinina.sistema.repository;

import com.clinina.sistema.model.entity.TipoAgendamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoAgendamentoRepository extends JpaRepository<TipoAgendamento, Long> {
    List<TipoAgendamento> findByAtivoTrueOrderByNomeAsc();
    boolean existsByNomeIgnoreCase(String nome);
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
