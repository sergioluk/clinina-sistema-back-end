package com.clinina.sistema.repository;

import com.clinina.sistema.model.entity.Agendamento;
import com.clinina.sistema.model.enums.StatusAgendamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    @Query("""
        SELECT a
        FROM Agendamento a
        WHERE a.inicio < :fim
          AND a.fim > :inicio
          AND (:funcionarioId IS NULL OR a.funcionario.id = :funcionarioId)
          AND a.status <> :statusCancelado
        ORDER BY a.inicio
        """)
    List<Agendamento> listarNoPeriodo(
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim,
            @Param("funcionarioId") Long funcionarioId,
            @Param("statusCancelado") StatusAgendamento statusCancelado
    );

    @Query("""
        SELECT COUNT(a) > 0
        FROM Agendamento a
        WHERE a.funcionario.id = :funcionarioId
          AND a.status <> :statusCancelado
          AND (:ignorarId IS NULL OR a.id <> :ignorarId)
          AND a.inicio < :fim
          AND a.fim > :inicio
        """)
    boolean existeConflito(
            @Param("funcionarioId") Long funcionarioId,
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim,
            @Param("ignorarId") Long ignorarId,
            @Param("statusCancelado") StatusAgendamento statusCancelado
    );
}
