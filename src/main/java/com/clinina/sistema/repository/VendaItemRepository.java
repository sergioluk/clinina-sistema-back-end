package com.clinina.sistema.repository;

import com.clinina.sistema.model.entity.VendaItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VendaItemRepository extends JpaRepository<VendaItem, Long> {
    @Query("select i from VendaItem i left join fetch i.produto where i.venda.id in :vendaIds")
    List<VendaItem> buscarPorVendas(@Param("vendaIds") List<Long> vendaIds);
}
