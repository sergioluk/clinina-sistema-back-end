package com.clinina.sistema.service;

import com.clinina.sistema.dto.agenda.request.*;
import com.clinina.sistema.dto.agenda.response.*;
import com.clinina.sistema.dto.venda.request.VendaItemCreateRequestDto;
import com.clinina.sistema.model.entity.*;
import com.clinina.sistema.model.enums.*;
import com.clinina.sistema.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AgendaService {

    private static final Set<StatusAgendamento> STATUS_EDITAVEIS = EnumSet.of(
            StatusAgendamento.AGENDADO,
            StatusAgendamento.CONFIRMADO,
            StatusAgendamento.EM_ESPERA,
            StatusAgendamento.ATRASADO
    );

    private static final Map<StatusAgendamento, Set<StatusAgendamento>> TRANSICOES_PERMITIDAS = Map.of(
            StatusAgendamento.AGENDADO, EnumSet.of(StatusAgendamento.CONFIRMADO, StatusAgendamento.EM_ESPERA,
                    StatusAgendamento.ATRASADO, StatusAgendamento.CANCELADO),
            StatusAgendamento.CONFIRMADO, EnumSet.of(StatusAgendamento.EM_ESPERA, StatusAgendamento.ATRASADO,
                    StatusAgendamento.CANCELADO),
            StatusAgendamento.EM_ESPERA, EnumSet.of(StatusAgendamento.ATRASADO, StatusAgendamento.CANCELADO),
            StatusAgendamento.ATRASADO, EnumSet.of(StatusAgendamento.CONFIRMADO, StatusAgendamento.EM_ESPERA,
                    StatusAgendamento.CANCELADO),
            StatusAgendamento.EM_ATENDIMENTO, EnumSet.of(StatusAgendamento.ANIMAL_PRONTO, StatusAgendamento.ATENDIDO),
            StatusAgendamento.ANIMAL_PRONTO, EnumSet.of(StatusAgendamento.ATENDIDO)
    );

    private final AgendamentoRepository agendamentoRepository;
    private final TipoAgendamentoRepository tipoAgendamentoRepository;
    private final ClienteRepository clienteRepository;
    private final AnimalRepository animalRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final ProdutosServicosRepository produtoRepository;
    private final VendaRepository vendaRepository;
    private final VendaService vendaService;
    private final ClienteService clienteService;

    public AgendaService(
            AgendamentoRepository agendamentoRepository,
            TipoAgendamentoRepository tipoAgendamentoRepository,
            ClienteRepository clienteRepository,
            AnimalRepository animalRepository,
            FuncionarioRepository funcionarioRepository,
            ProdutosServicosRepository produtoRepository,
            VendaRepository vendaRepository,
            VendaService vendaService,
            ClienteService clienteService
    ) {
        this.agendamentoRepository = agendamentoRepository;
        this.tipoAgendamentoRepository = tipoAgendamentoRepository;
        this.clienteRepository = clienteRepository;
        this.animalRepository = animalRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.produtoRepository = produtoRepository;
        this.vendaRepository = vendaRepository;
        this.vendaService = vendaService;
        this.clienteService = clienteService;
    }

    @Transactional
    public AnimalAgendamentoResponseDto buscarAnimalParaAgendamento(Long animalId) {
        return toAnimalResponse(buscarAnimal(animalId));
    }

    @Transactional
    public AgendamentoResponseDto buscarPorId(Long id) {
        return toResponse(buscarAgendamento(id));
    }

    public List<ProdutoPreferidoAgendaResponseDto> listarProdutosPreferidos(Long clienteId) {
        if (!clienteRepository.existsById(clienteId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado");
        }
        return vendaRepository.buscarProdutosPreferidos(clienteId,
                org.springframework.data.domain.PageRequest.of(0, 6));
    }

    @Transactional
    public List<AgendamentoCalendarioResponseDto> listar(Instant inicio, Instant fim, Long funcionarioId) {
        validarPeriodo(inicio, fim);
        return agendamentoRepository.listarNoPeriodo(inicio, fim, funcionarioId, StatusAgendamento.CANCELADO)
                .stream()
                .map(this::toCalendarResponse)
                .toList();
    }

    @Transactional
    public AgendamentoResponseDto criar(AgendamentoCreateRequestDto dto) {
        validarStatusInicial(dto.status());
        Agendamento agendamento = new Agendamento();
        preencherAgendamento(agendamento, dto);
        return toResponse(agendamentoRepository.save(agendamento));
    }

    @Transactional
    public AgendamentoResponseDto atualizar(Long id, AgendamentoCreateRequestDto dto) {
        Agendamento agendamento = buscarAgendamento(id);
        if (!STATUS_EDITAVEIS.contains(agendamento.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O agendamento não pode ser editado no status atual");
        }
        validarStatusInicial(dto.status());
        if (agendamento.getStatus() != dto.status()
                && !TRANSICOES_PERMITIDAS.getOrDefault(agendamento.getStatus(), Set.of()).contains(dto.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transição de status não permitida: " + agendamento.getStatus() + " para " + dto.status());
        }
        preencherAgendamento(agendamento, dto);
        return toResponse(agendamento);
    }

    @Transactional
    public AgendamentoResponseDto alterarStatus(Long id, AgendamentoStatusUpdateRequestDto dto) {
        Agendamento agendamento = buscarAgendamento(id);
        StatusAgendamento atual = agendamento.getStatus();
        StatusAgendamento novo = dto.status();
        if (atual == novo) {
            return toResponse(agendamento);
        }
        if (novo == StatusAgendamento.EM_ATENDIMENTO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Use a ação de iniciar para colocar o agendamento em atendimento");
        }
        if (!TRANSICOES_PERMITIDAS.getOrDefault(atual, Set.of()).contains(novo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transição de status não permitida: " + atual + " para " + novo);
        }
        if (novo == StatusAgendamento.ATENDIDO && agendamento.getVenda() != null) {
            vendaService.liberarVendaParaRecebimento(agendamento.getVenda().getId());
        }
        agendamento.setStatus(novo);
        return toResponse(agendamento);
    }

    @Transactional
    public AgendamentoResponseDto iniciar(Long id, IniciarAgendamentoRequestDto dto) {
        Agendamento agendamento = buscarAgendamento(id);
        if (dto == null || dto.caixaId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O caixa é obrigatório para iniciar o atendimento");
        }
        if (!STATUS_EDITAVEIS.contains(agendamento.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O agendamento não pode ser iniciado no status atual");
        }
        if (agendamento.getVenda() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este agendamento já possui uma venda");
        }

        if (agendamento.getTipoAgendamento().getFluxo() == FluxoAgendamento.BANHO_TOSA) {
            if (dto == null || dto.banhoTosa() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Os dados de banho e tosa são obrigatórios para este tipo de agendamento");
            }
            agendamento.setBanhoTosa(criarAtendimentoBanhoTosa(agendamento, dto.banhoTosa()));
        }

        List<VendaItemCreateRequestDto> itensVenda = agendamento.getItens().stream()
                .map(item -> new VendaItemCreateRequestDto(
                        item.getProduto().getId(),
                        agendamento.getAnimal().getId(),
                        agendamento.getFuncionario().getId(),
                        item.getQuantidade(), item.getValorUnitario(), BigDecimal.ZERO
                ))
                .toList();

        Venda venda = vendaService.criarVendaEmAtendimentoParaAgendamento(
                agendamento.getAnimal().getCliente().getId(),
                dto.caixaId(),
                agendamento.getAnimal().getId(),
                agendamento.getFuncionario().getId(),
                "Venda criada pelo agendamento " + agendamento.getId(), itensVenda
        );
        agendamento.setVenda(venda);
        agendamento.setStatus(StatusAgendamento.EM_ATENDIMENTO);
        return toResponse(agendamento);
    }

    public List<LocalizarClienteResponseDto> localizarCliente(LocalizarClienteRequestDto dto) {
        Set<Long> idsClientes = new HashSet<>();
        if (vazio(dto.clienteNome()) && vazio(dto.telefone()) && vazio(dto.animalNome())) {
            return List.of();
        }
        if (!vazio(dto.clienteNome())) {
            clienteRepository.buscarPorNome(normalize(dto.clienteNome()))
                    .forEach(cliente -> idsClientes.add(cliente.getId()));
        }
        if (!vazio(dto.telefone())) {
            clienteRepository.buscarPorTelefone(dto.telefone())
                    .forEach(cliente -> idsClientes.add(cliente.getId()));
        }
        if (!vazio(dto.animalNome())) {
            animalRepository.buscarPorNome(normalize(dto.animalNome())).stream()
                    .map(Animal::getCliente)
                    .filter(Objects::nonNull)
                    .forEach(cliente -> idsClientes.add(cliente.getId()));
        }
        if (idsClientes.isEmpty()) {
            return List.of();
        }
        return clienteRepository.buscarClientesComAnimais(idsClientes.stream().toList()).stream()
                .map(cliente -> new LocalizarClienteResponseDto(
                        cliente.getId(), cliente.getNomeCompleto(),
                        cliente.getAnimais().stream()
                                .map(animal -> new LocalizarClienteResponseDto.LocalizarClienteAnimalResponseDto(
                                        animal.getId(), animal.getNome()))
                                .toList()
                ))
                .toList();
    }

    private void preencherAgendamento(Agendamento agendamento, AgendamentoCreateRequestDto dto) {
        Animal animal = buscarAnimal(dto.animalId());
        TipoAgendamento tipo = tipoAgendamentoRepository.findById(dto.tipoAgendamentoId())
                .filter(TipoAgendamento::isAtivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Tipo de agendamento ativo não encontrado"));
        Funcionario funcionario = funcionarioRepository.findById(dto.funcionarioId())
                .filter(Funcionario::getAtivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Funcionário ativo não encontrado"));

        Instant fim = dto.inicio().plus(dto.duracaoMinutos(), ChronoUnit.MINUTES);
        if (agendamentoRepository.existeConflito(funcionario.getId(), dto.inicio(), fim,
                agendamento.getId(), StatusAgendamento.CANCELADO)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O funcionário já possui um agendamento neste horário");
        }

        agendamento.setAnimal(animal);
        agendamento.setTipoAgendamento(tipo);
        agendamento.setFuncionario(funcionario);
        agendamento.setInicio(dto.inicio());
        agendamento.setFim(fim);
        agendamento.setDuracaoMinutos(dto.duracaoMinutos());
        agendamento.setStatus(dto.status());
        agendamento.setObservacoes(limparTexto(dto.observacoes()));
        agendamento.substituirItens(criarItens(dto.itens()));
    }

    private List<AgendamentoItem> criarItens(List<AgendamentoItemRequestDto> itensDto) {
        if (itensDto == null || itensDto.isEmpty()) {
            return List.of();
        }
        Set<Long> produtosAdicionados = new HashSet<>();
        return itensDto.stream().map(dto -> {
            if (!produtosAdicionados.add(dto.produtoId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "O mesmo produto ou serviço não pode ser adicionado mais de uma vez");
            }
            Produto produto = produtoRepository.findById(dto.produtoId())
                    .filter(Produto::isAtivo)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Produto ou serviço ativo não encontrado"));
            AgendamentoItem item = new AgendamentoItem();
            item.setProduto(produto);
            item.setQuantidade(dto.quantidade());
            item.setValorUnitario(produto.getPreco());
            return item;
        }).toList();
    }

    private AtendimentoBanhoTosa criarAtendimentoBanhoTosa(
            Agendamento agendamento,
            AtendimentoBanhoTosaRequestDto dto
    ) {
        validarOpcaoNenhuma(dto.lesoes(), TipoLesao.NENHUMA, "lesões");
        validarOpcaoNenhuma(dto.acabamentos(), TipoAcabamento.NENHUM, "acabamentos");
        AtendimentoBanhoTosa atendimento = new AtendimentoBanhoTosa();
        atendimento.setAgendamento(agendamento);
        atendimento.setTipoBanho(dto.tipoBanho());
        atendimento.setTipoTosa(dto.tipoTosa() == null ? TipoTosa.NENHUMA : dto.tipoTosa());
        atendimento.setSituacoesPelo(copiar(dto.situacoesPelo()));
        atendimento.setLesoes(copiar(dto.lesoes()));
        atendimento.setAcabamentos(copiar(dto.acabamentos()));
        atendimento.setObjetosDeixados(copiar(dto.objetosDeixados()));
        return atendimento;
    }

    private <E extends Enum<E>> void validarOpcaoNenhuma(Set<E> valores, E nenhum, String campo) {
        if (valores != null && valores.size() > 1 && valores.contains(nenhum)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A opção NENHUM/NENHUMA não pode ser combinada com outras opções em " + campo);
        }
    }

    private <E> Set<E> copiar(Set<E> valores) {
        return valores == null ? new HashSet<>() : new HashSet<>(valores);
    }

    private Agendamento buscarAgendamento(Long id) {
        return agendamentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agendamento não encontrado"));
    }

    private Animal buscarAnimal(Long id) {
        return animalRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal não encontrado"));
    }

    private void validarStatusInicial(StatusAgendamento status) {
        if (!STATUS_EDITAVEIS.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Status inválido para cadastro ou edição de agendamento");
        }
    }

    private void validarPeriodo(Instant inicio, Instant fim) {
        if (!inicio.isBefore(fim)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A data inicial deve ser anterior à data final");
        }
    }

    private AnimalAgendamentoResponseDto toAnimalResponse(Animal animal) {
        Cliente tutor = animal.getCliente();
        return new AnimalAgendamentoResponseDto(
                tutor.getId(), tutor.getNomeCompleto(), telefonePrincipal(tutor),
                animal.getId(), animal.getNome(), animal.getEspecie(), animal.getRaca(), animal.getPelagem(),
                animal.getSexo(), animal.getFotoUrl()
        );
    }

    private String telefonePrincipal(Cliente cliente) {
        return cliente.getContatos().stream()
                .filter(contato -> EnumSet.of(TipoContato.WHATSAPP, TipoContato.CELULAR,
                        TipoContato.TELEFONE_FIXO, TipoContato.COMERCIAL).contains(contato.getTipoContato()))
                .min(Comparator.comparingInt(contato -> prioridadeTelefone(contato.getTipoContato())))
                .map(ClienteContato::getValor)
                .orElse(null);
    }

    private int prioridadeTelefone(TipoContato tipo) {
        return switch (tipo) {
            case WHATSAPP -> 0;
            case CELULAR -> 1;
            case TELEFONE_FIXO -> 2;
            case COMERCIAL -> 3;
            default -> 4;
        };
    }

    private AgendamentoCalendarioResponseDto toCalendarResponse(Agendamento agendamento) {
        return new AgendamentoCalendarioResponseDto(
                agendamento.getId(), agendamento.getAnimal().getNome(),
                agendamento.getAnimal().getCliente().getNomeCompleto(),
                agendamento.getTipoAgendamento().getNome(),
                agendamento.getFuncionario().getId(), agendamento.getFuncionario().getNome(),
                agendamento.getInicio(), agendamento.getFim(), agendamento.getStatus()
        );
    }

    private AgendamentoResponseDto toResponse(Agendamento agendamento) {
        List<AgendamentoItemResponseDto> itens = agendamento.getItens().stream()
                .map(item -> new AgendamentoItemResponseDto(
                        item.getProduto().getId(), item.getProduto().getNome(), item.getProduto().getTipo(),
                        item.getQuantidade(), item.getValorUnitario(),
                        item.getValorUnitario().multiply(item.getQuantidade())
                ))
                .toList();
        BigDecimal total = itens.stream().map(AgendamentoItemResponseDto::valorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        AtendimentoBanhoTosaResponseDto banhoTosa = agendamento.getBanhoTosa() == null ? null
                : new AtendimentoBanhoTosaResponseDto(
                        agendamento.getBanhoTosa().getTipoBanho(), agendamento.getBanhoTosa().getTipoTosa(),
                        Set.copyOf(agendamento.getBanhoTosa().getSituacoesPelo()),
                        Set.copyOf(agendamento.getBanhoTosa().getLesoes()),
                        Set.copyOf(agendamento.getBanhoTosa().getAcabamentos()),
                        Set.copyOf(agendamento.getBanhoTosa().getObjetosDeixados())
                );
        Cliente tutor = agendamento.getAnimal().getCliente();
        return new AgendamentoResponseDto(
                agendamento.getId(), toAnimalResponse(agendamento.getAnimal()),
                new TipoAgendamentoResponseDto(agendamento.getTipoAgendamento().getId(),
                        agendamento.getTipoAgendamento().getNome(), agendamento.getTipoAgendamento().getFluxo(),
                        agendamento.getTipoAgendamento().isAtivo()),
                agendamento.getFuncionario().getId(), agendamento.getFuncionario().getNome(),
                agendamento.getInicio(), agendamento.getFim(), agendamento.getDuracaoMinutos(),
                agendamento.getStatus(), agendamento.getObservacoes(), itens, total,
                agendamento.getVenda() == null ? null : agendamento.getVenda().getId(),
                clienteService.buscarSaldoDevedorPorId(tutor.getId()), banhoTosa
        );
    }

    private boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }

    private String limparTexto(String valor) {
        return vazio(valor) ? null : valor.trim();
    }

    private String normalize(String texto) {
        return java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "")
                .replaceAll("[^a-zA-Z0-9 ]", "")
                .toLowerCase()
                .trim();
    }
}
