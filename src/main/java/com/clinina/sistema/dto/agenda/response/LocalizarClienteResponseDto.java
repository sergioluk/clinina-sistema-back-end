package com.clinina.sistema.dto.agenda.response;

import java.util.List;

public record LocalizarClienteResponseDto(
        Long clienteId,
        String clienteNome,
        List<LocalizarClienteAnimalResponseDto> animais
) {

    public record LocalizarClienteAnimalResponseDto(
            Long animalId,
            String animalNome
    ) {}
}