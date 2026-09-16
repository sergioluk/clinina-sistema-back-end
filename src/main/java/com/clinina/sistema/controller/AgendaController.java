package com.clinina.sistema.controller;

import com.clinina.sistema.dto.agenda.request.LocalizarClienteRequestDto;
import com.clinina.sistema.dto.agenda.response.LocalizarClienteResponseDto;
import com.clinina.sistema.service.AgendaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/agenda")
public class AgendaController {

    private final AgendaService agendaService;

    public AgendaController(AgendaService agendaService) {
        this.agendaService = agendaService;
    }

    @GetMapping("/buscar")
    public List<LocalizarClienteResponseDto> localizarCliente(
            @ModelAttribute LocalizarClienteRequestDto dto
    ) {

        return agendaService.localizarCliente(dto);
    }

}
