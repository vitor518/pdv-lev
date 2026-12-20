package app.plataforma.venda;

import app.plataforma.audit.AuditService;
import app.plataforma.cliente.ClienteRepository;
import app.plataforma.catalogo.Produto;
import app.plataforma.catalogo.ProdutoRepository;
import app.plataforma.catalogo.StatusProduto;
import app.plataforma.common.ApiException;
import app.plataforma.common.PageResponse;
import app.plataforma.security.AuthenticatedPrincipal;
import app.plataforma.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class VendaService {
    public record ItemRequest(@NotNull UUID produtoId, @NotNull @Min(1) @Max(10_000) Integer qtd) {}

    public record VendaRequest(UUID operationId, UUID clienteId, MeioPagamento meioPagamentoInformado,
                               @NotEmpty @Size(max = 200) List<@Valid @NotNull ItemRequest> itens) {}

    public record CancelamentoRequest(@NotBlank @Size(max = 300) String motivo) {}

    public record ItemResponse(UUID produtoId, String produtoNome, int qtd, BigDecimal precoUnitario, BigDecimal subtotal) {}

    public record VendaResponse(UUID id, Instant data, StatusVenda status, BigDecimal total, UUID clienteId,
                                String clienteNome, MeioPagamento meioPagamentoInformado, List<ItemResponse> itens,
                                Instant canceladaEm, String motivoCancelamento) {}

    public record VendaResumo(UUID id, Instant data, StatusVenda status, BigDecimal total, UUID clienteId,
                              String clienteNome, MeioPagamento meioPagamentoInformado, int quantidadeItens) {}

    private static final Instant FUTURO = Instant.parse("2100-01-01T00:00:00Z");

    private final VendaRepository vendas;
    private final ProdutoRepository produtos;
    private final ClienteRepository clientes;
    private final AuditService audit;
    private final Clock clock;
    private final ZoneId zone;
    private final TransactionTemplate tx;

    public VendaService(VendaRepository vendas, ProdutoRepository produtos, ClienteRepository clientes,
                        AuditService audit, Clock clock, ZoneId zone, PlatformTransactionManager txManager) {
        this.vendas = vendas;
        this.produtos = produtos;
        this.clientes = clientes;
        this.audit = audit;
        this.clock = clock;
        this.zone = zone;
        this.tx = new TransactionTemplate(txManager);
    }

    /**
     * Cria a venda de forma atomica: baixa de estoque condicional (nunca negativo), preco sempre do servidor,
     * idempotente por operationId (repetir a mesma operacao devolve a venda original, sem duplicar).
     */
    public VendaResponse criar(VendaRequest req) {
        AuthenticatedPrincipal me = CurrentUser.require();
        try {
            return tx.execute(status -> criarTx(me, req));
        } catch (DataIntegrityViolationException e) {
            if (req.operationId() != null) {
                return tx.execute(status -> vendas.findByTenantIdAndOperationId(me.tenantId(), req.operationId())
                        .map(v -> toResponse(me.tenantId(), v))
                        .orElseThrow(() -> e));
            }
            throw e;
        }
    }

    private VendaResponse criarTx(AuthenticatedPrincipal me, VendaRequest req) {
        UUID tenantId = me.tenantId();
        if (req.operationId() != null) {
            var existente = vendas.findByTenantIdAndOperationId(tenantId, req.operationId());
            if (existente.isPresent()) {
                return toResponse(tenantId, existente.get());
            }
        }
        if (req.clienteId() != null
                && clientes.findByIdAndTenantId(req.clienteId(), tenantId).isEmpty()) {
            throw ApiException.unprocessable("cliente_invalido", "Cliente inexistente");
        }
        // Consolida itens repetidos e ordena por id: ordem estavel de bloqueio evita deadlock entre vendas.
        Map<UUID, Integer> qtds = new TreeMap<>();
        for (ItemRequest i : req.itens()) {
            qtds.merge(i.produtoId(), i.qtd(), Integer::sum);
        }
        Venda venda = new Venda(tenantId, clock.instant(), req.clienteId(), req.meioPagamentoInformado(), req.operationId());
        for (Map.Entry<UUID, Integer> e : qtds.entrySet()) {
            if (e.getValue() > 10_000) {
                throw ApiException.unprocessable("quantidade_invalida", "Quantidade acima do limite por item");
            }
            Produto p = produtos.findByIdAndTenantId(e.getKey(), tenantId)
                    .orElseThrow(() -> ApiException.unprocessable("produto_inexistente", "Produto inexistente"));
            if (p.getStatus() != StatusProduto.ATIVO) {
                throw ApiException.unprocessable("produto_indisponivel", "Produto indisponivel: " + p.getNome());
            }
            UUID produtoId = p.getId();
            String nome = p.getNome();
            BigDecimal preco = p.getPreco();
            if (produtos.baixarEstoque(produtoId, tenantId, e.getValue()) == 0) {
                throw ApiException.conflict("estoque_insuficiente", "Estoque insuficiente: " + nome);
            }
            venda.adicionarItem(new VendaItem(tenantId, venda, produtoId, nome, e.getValue(), preco));
        }
        vendas.save(venda);
        audit.record(tenantId, me.userId(), "VENDA_CRIADA", "venda", venda.getId(),
                Map.of("total", venda.getTotal().toPlainString(), "itens", qtds.size()));
        return toResponse(tenantId, venda);
    }

    /** Cancela (nao apaga) e devolve o estoque, tudo na mesma transacao. */
    public VendaResponse cancelar(UUID id, String motivo) {
        AuthenticatedPrincipal me = CurrentUser.require();
        return tx.execute(status -> {
            Venda v = vendas.findParaCancelar(id, me.tenantId())
                    .orElseThrow(() -> ApiException.notFound("Venda nao encontrada"));
            if (v.getStatus() == StatusVenda.CANCELADA) {
                throw ApiException.conflict("venda_ja_cancelada", "Venda ja cancelada");
            }
            List<VendaItem> itens = new ArrayList<>(v.getItens()); // inicializa antes dos updates em lote
            v.cancelar(clock.instant(), me.userId(), motivo.trim());
            for (VendaItem item : itens) {
                produtos.reporEstoque(item.getProdutoId(), me.tenantId(), item.getQtd());
            }
            audit.record(me.tenantId(), me.userId(), "VENDA_CANCELADA", "venda", id, Map.of("motivo", motivo.trim()));
            return toResponse(me.tenantId(), v);
        });
    }

    public VendaResponse buscar(UUID id) {
        AuthenticatedPrincipal me = CurrentUser.require();
        return tx.execute(status -> vendas.findByIdAndTenantId(id, me.tenantId())
                .map(v -> toResponse(me.tenantId(), v))
                .orElseThrow(() -> ApiException.notFound("Venda nao encontrada")));
    }

    public PageResponse<VendaResumo> listar(LocalDate dataInicio, LocalDate dataFim, Pageable pageable) {
        AuthenticatedPrincipal me = CurrentUser.require();
        Instant ini = dataInicio == null ? Instant.EPOCH : dataInicio.atStartOfDay(zone).toInstant();
        Instant fim = dataFim == null ? FUTURO : dataFim.plusDays(1).atStartOfDay(zone).toInstant();
        return tx.execute(status -> {
            var page = vendas.findByTenantIdAndDataGreaterThanEqualAndDataLessThan(me.tenantId(), ini, fim, pageable);
            Map<UUID, String> nomes = nomesClientes(me.tenantId(), page.getContent().stream().map(Venda::getClienteId).toList());
            return PageResponse.of(page, v -> new VendaResumo(v.getId(), v.getData(), v.getStatus(), v.getTotal(),
                    v.getClienteId(), v.getClienteId() == null ? null : nomes.get(v.getClienteId()),
                    v.getMeioPagamentoInformado(), v.getItens().size()));
        });
    }

    Map<UUID, String> nomesClientes(UUID tenantId, List<UUID> ids) {
        List<UUID> distintos = ids.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (distintos.isEmpty()) {
            return Map.of();
        }
        return clientes.nomesPorIds(tenantId, distintos).stream()
                .collect(Collectors.toMap(ClienteRepository.IdNome::getId, ClienteRepository.IdNome::getNome, (a, b) -> a, HashMap::new));
    }

    private VendaResponse toResponse(UUID tenantId, Venda v) {
        String nome = v.getClienteId() == null ? null : nomesClientes(tenantId, List.of(v.getClienteId())).get(v.getClienteId());
        List<ItemResponse> itens = v.getItens().stream()
                .map(i -> new ItemResponse(i.getProdutoId(), i.getNomeSnapshot(), i.getQtd(), i.getPrecoUnit(), i.subtotal()))
                .toList();
        return new VendaResponse(v.getId(), v.getData(), v.getStatus(), v.getTotal(), v.getClienteId(), nome,
                v.getMeioPagamentoInformado(), itens, v.getCanceladaEm(), v.getMotivoCancelamento());
    }
}
