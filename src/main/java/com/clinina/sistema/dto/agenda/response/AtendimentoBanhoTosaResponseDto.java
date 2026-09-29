package com.clinina.sistema.dto.agenda.response;

import com.clinina.sistema.model.enums.*;

import java.util.Set;

public record AtendimentoBanhoTosaResponseDto(
        TipoBanho tipoBanho,
        TipoTosa tipoTosa,
        Set<SituacaoPelo> situacoesPelo,
        Set<TipoLesao> lesoes,
        Set<TipoAcabamento> acabamentos,
        Set<ObjetoDeixado> objetosDeixados
) {
}
