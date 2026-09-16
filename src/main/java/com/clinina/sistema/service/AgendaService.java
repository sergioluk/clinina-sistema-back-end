package com.clinina.sistema.service;

import com.clinina.sistema.dto.agenda.request.LocalizarClienteRequestDto;
import com.clinina.sistema.dto.agenda.response.LocalizarClienteResponseDto;
import com.clinina.sistema.model.entity.Animal;
import com.clinina.sistema.model.entity.Cliente;
import com.clinina.sistema.repository.AnimalRepository;
import com.clinina.sistema.repository.ClienteRepository;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AgendaService {

    private final ClienteRepository clienteRepository;
    private final AnimalRepository animalRepository;

    public AgendaService(
            ClienteRepository clienteRepository,
            AnimalRepository animalRepository
    ) {
        this.clienteRepository = clienteRepository;
        this.animalRepository = animalRepository;
    }

    public List<LocalizarClienteResponseDto> localizarCliente(LocalizarClienteRequestDto dto) {

        Set<Long> idsClientes = new HashSet<>();

        boolean semFiltro = (dto.clienteNome() == null || dto.clienteNome().isBlank())
                        && (dto.telefone() == null || dto.telefone().isBlank())
                        && (dto.animalNome() == null || dto.animalNome().isBlank());

        if (semFiltro) {
            return List.of();
        }

        if(dto.clienteNome() != null && !dto.clienteNome().isBlank()) {

            List<Cliente> clientes = clienteRepository.buscarPorNome(normalize(dto.clienteNome()));
            clientes.forEach(c -> idsClientes.add(c.getId()));
        }

        if(dto.telefone() != null && !dto.telefone().isBlank()) {
            List<Cliente> clientes = clienteRepository.buscarPorTelefone(dto.telefone());
            clientes.forEach(c -> idsClientes.add(c.getId()));
        }

        if(dto.animalNome() != null && !dto.animalNome().isBlank()) {
            List<Animal> animais = animalRepository.buscarPorNome(normalize(dto.animalNome()));
            animais.forEach(animal -> {
                if(animal.getCliente() != null) {
                    idsClientes.add(animal.getCliente().getId());
                }
            });
        }

        if(idsClientes.isEmpty()) {
            return List.of();
        }

        List<Cliente> clientes = clienteRepository.buscarClientesComAnimais(idsClientes.stream().toList());

        return clientes.stream()
                .map(cliente -> {
                    List<LocalizarClienteResponseDto.LocalizarClienteAnimalResponseDto> animais =
                            cliente.getAnimais()
                                    .stream()
                                    .map(animal ->
                                            new LocalizarClienteResponseDto.LocalizarClienteAnimalResponseDto(
                                                    animal.getId(),
                                                    animal.getNome()
                                            )
                                    )
                                    .toList();


                    return new LocalizarClienteResponseDto(
                            cliente.getId(),
                            cliente.getNomeCompleto(),
                            animais
                    );

                })
                .toList();

    }

    private String normalize(String texto) {
        return java.text.Normalizer
                .normalize(
                        texto,
                        java.text.Normalizer.Form.NFD
                )
                .replaceAll("[^\\p{ASCII}]", "")
                .replaceAll("[^a-zA-Z0-9 ]", "")
                .toLowerCase()
                .trim();
    }

}
