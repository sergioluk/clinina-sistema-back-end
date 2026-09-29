package com.clinina.sistema.service;

import com.clinina.sistema.dto.agenda.request.*;
import com.clinina.sistema.dto.agenda.response.ProdutoPreferidoAgendaResponseDto;
import com.clinina.sistema.model.entity.*;
import com.clinina.sistema.model.enums.*;
import com.clinina.sistema.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgendaServiceTest {

    @Mock private AgendamentoRepository agendamentoRepository;
    @Mock private TipoAgendamentoRepository tipoAgendamentoRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private AnimalRepository animalRepository;
    @Mock private FuncionarioRepository funcionarioRepository;
    @Mock private ProdutosServicosRepository produtoRepository;
    @Mock private VendaRepository vendaRepository;
    @Mock private VendaService vendaService;
    @Mock private ClienteService clienteService;

    private AgendaService service;
    private Animal animal;
    private TipoAgendamento tipo;
    private Funcionario funcionario;

    @BeforeEach
    void setUp() {
        service = new AgendaService(agendamentoRepository, tipoAgendamentoRepository, clienteRepository,
                animalRepository, funcionarioRepository, produtoRepository, vendaRepository,
                vendaService, clienteService);

        Cliente tutor = new Cliente();
        tutor.setId(10L);
        tutor.setNomeCompleto("Lucas Vinicius");
        tutor.setContatos(new ArrayList<>());

        animal = new Animal();
        animal.setId(20L);
        animal.setNome("Simba");
        animal.setEspecie(EspecieAnimal.CANINO);
        animal.setSexo(SexoAnimal.MACHO);
        animal.setCliente(tutor);

        tipo = new TipoAgendamento();
        tipo.setId(30L);
        tipo.setNome("Banho e tosa");
        tipo.setFluxo(FluxoAgendamento.BANHO_TOSA);
        tipo.setAtivo(true);

        funcionario = new Funcionario();
        funcionario.setId(40L);
        funcionario.setNome("Fábio Castro");
        funcionario.setAtivo(true);
    }

    @Test
    void deveCriarAgendamentoSemItens() {
        mockCadastrosBasicos();
        when(agendamentoRepository.existeConflito(anyLong(), any(), any(), isNull(), any())).thenReturn(false);
        when(agendamentoRepository.save(any())).thenAnswer(invocation -> {
            Agendamento salvo = invocation.getArgument(0);
            salvo.setId(1L);
            return salvo;
        });
        when(clienteService.buscarSaldoDevedorPorId(10L)).thenReturn(BigDecimal.ZERO);

        Instant inicio = Instant.parse("2026-09-21T12:00:00Z");
        var response = service.criar(new AgendamentoCreateRequestDto(
                20L, 30L, 40L, inicio, 120, StatusAgendamento.AGENDADO, "Observação", null));

        assertEquals(1L, response.id());
        assertEquals(inicio.plusSeconds(7200), response.fim());
        assertTrue(response.itens().isEmpty());
        assertEquals("Lucas Vinicius", response.animal().tutorNome());
    }

    @Test
    void deveImpedirConflitoDeHorarioDoFuncionario() {
        mockCadastrosBasicos();
        when(agendamentoRepository.existeConflito(anyLong(), any(), any(), isNull(), any())).thenReturn(true);

        var dto = new AgendamentoCreateRequestDto(
                20L, 30L, 40L, Instant.parse("2026-09-21T12:00:00Z"),
                60, StatusAgendamento.AGENDADO, null, null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.criar(dto));
        assertEquals(409, exception.getStatusCode().value());
        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    void deveIniciarBanhoTosaECriarVendaMesmoSemItens() {
        Agendamento agendamento = agendamentoExistente(StatusAgendamento.CONFIRMADO);
        when(agendamentoRepository.findById(1L)).thenReturn(Optional.of(agendamento));
        when(clienteService.buscarSaldoDevedorPorId(10L)).thenReturn(BigDecimal.ZERO);

        Venda venda = new Venda();
        venda.setId(99L);
        when(vendaService.criarVendaEmAtendimentoParaAgendamento(
                eq(10L), eq(70L), eq(20L), eq(40L), anyString(), anyList())).thenReturn(venda);

        var banhoTosa = new AtendimentoBanhoTosaRequestDto(
                TipoBanho.CARRAPATICIDA,
                TipoTosa.MEDIA,
                Set.of(SituacaoPelo.LONGO, SituacaoPelo.EMBOLADO),
                Set.of(TipoLesao.NENHUMA),
                Set.of(TipoAcabamento.PERFUME),
                Set.of(ObjetoDeixado.COLEIRA)
        );
        var response = service.iniciar(1L, new IniciarAgendamentoRequestDto(70L, banhoTosa));

        assertEquals(StatusAgendamento.EM_ATENDIMENTO, response.status());
        assertEquals(99L, response.vendaId());
        assertEquals(TipoBanho.CARRAPATICIDA, response.banhoTosa().tipoBanho());
        verify(vendaService).criarVendaEmAtendimentoParaAgendamento(
                eq(10L), eq(70L), eq(20L), eq(40L), anyString(), argThat(java.util.List::isEmpty));
    }

    @Test
    void deveAceitarBanhoSemTosa() {
        Agendamento agendamento = agendamentoExistente(StatusAgendamento.AGENDADO);
        when(agendamentoRepository.findById(1L)).thenReturn(Optional.of(agendamento));
        when(clienteService.buscarSaldoDevedorPorId(10L)).thenReturn(BigDecimal.ZERO);
        Venda venda = new Venda();
        venda.setId(100L);
        when(vendaService.criarVendaEmAtendimentoParaAgendamento(
                eq(10L), eq(70L), eq(20L), eq(40L), anyString(), anyList())).thenReturn(venda);

        var banhoSemTosa = new AtendimentoBanhoTosaRequestDto(
                TipoBanho.SIMPLES, null, Set.of(), Set.of(), Set.of(), Set.of());

        var response = service.iniciar(1L, new IniciarAgendamentoRequestDto(70L, banhoSemTosa));

        assertEquals(TipoTosa.NENHUMA, response.banhoTosa().tipoTosa());
        assertEquals(StatusAgendamento.EM_ATENDIMENTO, response.status());
    }

    @Test
    void deveExigirAcaoIniciarParaStatusEmAtendimento() {
        Agendamento agendamento = agendamentoExistente(StatusAgendamento.AGENDADO);
        when(agendamentoRepository.findById(1L)).thenReturn(Optional.of(agendamento));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.alterarStatus(1L,
                        new AgendamentoStatusUpdateRequestDto(StatusAgendamento.EM_ATENDIMENTO)));

        assertEquals(409, exception.getStatusCode().value());
        verifyNoInteractions(vendaService);
    }

    @Test
    void deveLiberarVendaAoFinalizarAtendimento() {
        Agendamento agendamento = agendamentoExistente(StatusAgendamento.ANIMAL_PRONTO);
        Venda venda = new Venda();
        venda.setId(99L);
        agendamento.setVenda(venda);
        when(agendamentoRepository.findById(1L)).thenReturn(Optional.of(agendamento));
        when(clienteService.buscarSaldoDevedorPorId(10L)).thenReturn(BigDecimal.valueOf(144.90));

        var response = service.alterarStatus(1L,
                new AgendamentoStatusUpdateRequestDto(StatusAgendamento.ATENDIDO));

        assertEquals(StatusAgendamento.ATENDIDO, response.status());
        verify(vendaService).liberarVendaParaRecebimento(99L);
    }

    @Test
    void deveListarNoMaximoSeisProdutosPreferidosDoCliente() {
        Instant ultimaCompra = Instant.parse("2026-09-20T12:00:00Z");
        var esperado = List.of(new ProdutoPreferidoAgendaResponseDto(
                50L, "Banho e tosa", TipoProduto.SERVICO, BigDecimal.valueOf(160), 7L, ultimaCompra));
        when(clienteRepository.existsById(10L)).thenReturn(true);
        when(vendaRepository.buscarProdutosPreferidos(eq(10L), any())).thenReturn(esperado);

        var resultado = service.listarProdutosPreferidos(10L);

        assertEquals(esperado, resultado);
        verify(vendaRepository).buscarProdutosPreferidos(eq(10L), argThat(pageable ->
                pageable.getPageNumber() == 0 && pageable.getPageSize() == 6));
    }

    private void mockCadastrosBasicos() {
        when(animalRepository.findById(20L)).thenReturn(Optional.of(animal));
        when(tipoAgendamentoRepository.findById(30L)).thenReturn(Optional.of(tipo));
        when(funcionarioRepository.findById(40L)).thenReturn(Optional.of(funcionario));
    }

    private Agendamento agendamentoExistente(StatusAgendamento status) {
        Agendamento agendamento = new Agendamento();
        agendamento.setId(1L);
        agendamento.setAnimal(animal);
        agendamento.setTipoAgendamento(tipo);
        agendamento.setFuncionario(funcionario);
        agendamento.setInicio(Instant.parse("2026-09-21T12:00:00Z"));
        agendamento.setFim(Instant.parse("2026-09-21T14:00:00Z"));
        agendamento.setDuracaoMinutos(120);
        agendamento.setStatus(status);
        agendamento.setItens(new ArrayList<>());
        return agendamento;
    }
}
