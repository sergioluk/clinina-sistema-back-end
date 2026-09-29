package com.clinina.sistema.dto.agenda.request;

import com.clinina.sistema.model.enums.*;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record AtendimentoBanhoTosaRequestDto(
        @NotNull TipoBanho tipoBanho,
        TipoTosa tipoTosa,
        Set<SituacaoPelo> situacoesPelo,
        Set<TipoLesao> lesoes,
        Set<TipoAcabamento> acabamentos,
        Set<ObjetoDeixado> objetosDeixados
) {
}
