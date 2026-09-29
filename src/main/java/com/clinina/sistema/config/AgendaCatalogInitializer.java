package com.clinina.sistema.config;

import com.clinina.sistema.model.entity.TipoAgendamento;
import com.clinina.sistema.model.enums.FluxoAgendamento;
import com.clinina.sistema.repository.TipoAgendamentoRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AgendaCatalogInitializer implements ApplicationRunner {

    private final TipoAgendamentoRepository repository;

    public AgendaCatalogInitializer(TipoAgendamentoRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        criarSeNaoExistir("Banho e tosa", FluxoAgendamento.BANHO_TOSA);
        criarSeNaoExistir("Consulta", FluxoAgendamento.CLINICO);
        criarSeNaoExistir("Cirurgia", FluxoAgendamento.CLINICO);
        criarSeNaoExistir("Atendimento simplificado", FluxoAgendamento.SIMPLIFICADO);
    }

    private void criarSeNaoExistir(String nome, FluxoAgendamento fluxo) {
        if (repository.existsByNomeIgnoreCase(nome)) {
            return;
        }
        TipoAgendamento tipo = new TipoAgendamento();
        tipo.setNome(nome);
        tipo.setFluxo(fluxo);
        tipo.setAtivo(true);
        repository.save(tipo);
    }
}
