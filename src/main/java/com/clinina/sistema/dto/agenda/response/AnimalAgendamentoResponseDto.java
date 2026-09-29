package com.clinina.sistema.dto.agenda.response;

import com.clinina.sistema.model.enums.EspecieAnimal;
import com.clinina.sistema.model.enums.SexoAnimal;

public record AnimalAgendamentoResponseDto(
        Long tutorId,
        String tutorNome,
        String tutorTelefone,
        Long animalId,
        String animalNome,
        EspecieAnimal especie,
        String raca,
        String pelagem,
        SexoAnimal sexo,
        String fotoUrl
) {
}
