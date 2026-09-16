package com.clinina.sistema.repository;

import com.clinina.sistema.model.entity.Animal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AnimalRepository  extends JpaRepository<Animal, Long> {
    List<Animal> findByClienteId(Long clienteId);

    List<Animal> findTop20ByNomeNormalizadoContaining(String termo);

    @Query("""
        SELECT a
        FROM Animal a
        WHERE a.nomeNormalizado LIKE CONCAT('%', :termo, '%')
        ORDER BY
        CASE 
            WHEN a.nomeNormalizado LIKE CONCAT(:termo, '%') THEN 0
            ELSE 1
        END,
        a.nome
    """)
    List<Animal> buscarPorNome(
            @Param("termo") String termo
    );
}
