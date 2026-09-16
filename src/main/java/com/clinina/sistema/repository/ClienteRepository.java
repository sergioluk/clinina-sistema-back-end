package com.clinina.sistema.repository;

import com.clinina.sistema.model.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    List<Cliente> findTop20ByNomeNormalizadoContaining(String termo);

    @Query("""
    SELECT c
    FROM Cliente c
    LEFT JOIN FETCH c.animais
    ORDER BY c.nomeCompleto
    """)
    List<Cliente> buscarClientesComAnimais();

    @Query("""
        SELECT c
        FROM Cliente c
        WHERE c.nomeNormalizado LIKE CONCAT('%', :termo, '%')
        ORDER BY
        CASE 
            WHEN c.nomeNormalizado LIKE CONCAT(:termo, '%') THEN 0
            ELSE 1
        END,
        c.nomeCompleto
    """)
    List<Cliente> buscarPorNome(
            @Param("termo") String termo
    );

    @Query("""
        SELECT DISTINCT c
        FROM Cliente c
        JOIN c.contatos contato
        WHERE contato.valor LIKE CONCAT('%', :telefone, '%')
        AND contato.tipoContato IN (
            com.clinina.sistema.model.enums.TipoContato.CELULAR,
            com.clinina.sistema.model.enums.TipoContato.TELEFONE_FIXO,
            com.clinina.sistema.model.enums.TipoContato.WHATSAPP
        )
    """)
    List<Cliente> buscarPorTelefone(
            @Param("telefone") String telefone
    );

    @Query("""
        SELECT DISTINCT c
        FROM Cliente c
        LEFT JOIN FETCH c.animais
        WHERE c.id IN :ids
    """)
    List<Cliente> buscarClientesComAnimais(
            @Param("ids") List<Long> ids
    );
}
