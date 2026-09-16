package com.clinina.sistema.dto.agenda.request;

public record LocalizarClienteRequestDto(
        String clienteNome,
        String telefone,
        String animalNome
) {}
