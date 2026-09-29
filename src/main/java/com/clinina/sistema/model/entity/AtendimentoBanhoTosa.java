package com.clinina.sistema.model.entity;

import com.clinina.sistema.model.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "tb_atendimentos_banho_tosa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class AtendimentoBanhoTosa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agendamento_id", nullable = false, unique = true)
    private Agendamento agendamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_banho", nullable = false, length = 30)
    private TipoBanho tipoBanho;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_tosa", nullable = false, length = 30)
    private TipoTosa tipoTosa;

    @ElementCollection
    @CollectionTable(name = "tb_atendimento_situacoes_pelo", joinColumns = @JoinColumn(name = "atendimento_id"))
    @Column(name = "situacao", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private Set<SituacaoPelo> situacoesPelo = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "tb_atendimento_lesoes", joinColumns = @JoinColumn(name = "atendimento_id"))
    @Column(name = "lesao", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private Set<TipoLesao> lesoes = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "tb_atendimento_acabamentos", joinColumns = @JoinColumn(name = "atendimento_id"))
    @Column(name = "acabamento", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private Set<TipoAcabamento> acabamentos = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "tb_atendimento_objetos_deixados", joinColumns = @JoinColumn(name = "atendimento_id"))
    @Column(name = "objeto", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private Set<ObjetoDeixado> objetosDeixados = new HashSet<>();
}
