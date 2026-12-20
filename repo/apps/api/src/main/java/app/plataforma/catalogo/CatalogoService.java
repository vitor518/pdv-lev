package app.plataforma.catalogo;

import static app.plataforma.catalogo.CatalogoDtos.*;

import app.plataforma.audit.AuditService;
import app.plataforma.common.ApiException;
import app.plataforma.config.AppProperties;
import app.plataforma.security.CurrentUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogoService {
    private final CategoriaRepository categorias;
    private final ProdutoRepository produtos;
    private final AuditService audit;
    private final Clock clock;
    private final AppProperties props;

    public CatalogoService(CategoriaRepository categorias, ProdutoRepository produtos, AuditService audit, Clock clock,
                           AppProperties props) {
        this.props = props;
        this.categorias = categorias;
        this.produtos = produtos;
        this.audit = audit;
        this.clock = clock;
    }

    // ---------- Categorias ----------

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarCategorias() {
        return categorias.findByTenantIdOrderByNomeAsc(CurrentUser.tenantId()).stream().map(CategoriaResponse::of).toList();
    }

    @Transactional
    public CategoriaResponse criarCategoria(CategoriaRequest req) {
        UUID tenantId = CurrentUser.tenantId();
        String nome = req.nome().trim();
        if (categorias.existsByTenantIdAndNomeIgnoreCase(tenantId, nome)) {
            throw ApiException.conflict("categoria_duplicada", "Ja existe uma categoria com esse nome");
        }
        Categoria c = categorias.save(new Categoria(tenantId, nome, req.descricao(), req.icone()));
        audit.recordCurrent("CATEGORIA_CRIADA", "categoria", c.getId(), Map.of("nome", nome));
        return CategoriaResponse.of(c);
    }

    @Transactional
    public CategoriaResponse atualizarCategoria(UUID id, CategoriaRequest req) {
        UUID tenantId = CurrentUser.tenantId();
        Categoria c = categorias.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> ApiException.notFound("Categoria nao encontrada"));
        String nome = req.nome().trim();
        if (categorias.existsByTenantIdAndNomeIgnoreCaseAndIdNot(tenantId, nome, id)) {
            throw ApiException.conflict("categoria_duplicada", "Ja existe uma categoria com esse nome");
        }
        c.atualizar(nome, req.descricao(), req.icone());
        categorias.save(c);
        audit.recordCurrent("CATEGORIA_ATUALIZADA", "categoria", id, Map.of("nome", nome));
        return CategoriaResponse.of(c);
    }

    @Transactional
    public void excluirCategoria(UUID id) {
        UUID tenantId = CurrentUser.tenantId();
        Categoria c = categorias.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> ApiException.notFound("Categoria nao encontrada"));
        if (produtos.existsByTenantIdAndCategoriaId(tenantId, id)) {
            throw ApiException.conflict("categoria_em_uso", "Categoria possui produtos. Mova ou exclua os produtos primeiro");
        }
        c.excluir(clock.instant());
        categorias.save(c);
        audit.recordCurrent("CATEGORIA_EXCLUIDA", "categoria", id, null);
    }

    // ---------- Produtos ----------

    @Transactional(readOnly = true)
    public app.plataforma.common.PageResponse<ProdutoResponse> listarProdutos(
            String nome, UUID categoriaId, StatusProduto status, BigDecimal precoMin, BigDecimal precoMax,
            boolean estoqueBaixo, Pageable pageable) {
        Specification<Produto> spec = ProdutoSpecs.tenant(CurrentUser.tenantId());
        if (nome != null && !nome.isBlank()) spec = spec.and(ProdutoSpecs.nomeContem(nome.trim()));
        if (categoriaId != null) spec = spec.and(ProdutoSpecs.categoria(categoriaId));
        if (status != null) spec = spec.and(ProdutoSpecs.status(status));
        if (precoMin != null) spec = spec.and(ProdutoSpecs.precoMin(precoMin));
        if (precoMax != null) spec = spec.and(ProdutoSpecs.precoMax(precoMax));
        if (estoqueBaixo) spec = spec.and(ProdutoSpecs.estoqueMenorQue(props.estoque().limiteBaixo()));
        Page<Produto> page = produtos.findAll(spec, pageable);
        return app.plataforma.common.PageResponse.of(page, ProdutoResponse::of);
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscarProduto(UUID id) {
        return ProdutoResponse.of(carregarProduto(id));
    }

    @Transactional
    public ProdutoResponse criarProduto(ProdutoCreateRequest req) {
        UUID tenantId = CurrentUser.tenantId();
        Categoria categoria = categoriaDoTenant(req.categoriaId(), tenantId);
        Produto p = produtos.save(new Produto(tenantId, categoria, req.nome().trim(), req.descricao(),
                req.preco().setScale(2, RoundingMode.HALF_UP), req.quantidadeEstoque(),
                req.status() == null ? StatusProduto.ATIVO : req.status()));
        audit.recordCurrent("PRODUTO_CRIADO", "produto", p.getId(),
                Map.of("nome", p.getNome(), "preco", p.getPreco().toPlainString(),
                        "estoqueInicial", p.getQuantidadeEstoque()));
        return ProdutoResponse.of(p);
    }

    @Transactional
    public ProdutoResponse atualizarProduto(UUID id, ProdutoUpdateRequest req) {
        UUID tenantId = CurrentUser.tenantId();
        Produto p = carregarProduto(id);
        BigDecimal precoAntigo = p.getPreco();
        Categoria categoria = categoriaDoTenant(req.categoriaId(), tenantId);
        BigDecimal novoPreco = req.preco().setScale(2, RoundingMode.HALF_UP);
        p.atualizar(req.nome().trim(), req.descricao(), novoPreco, categoria, req.status());
        produtos.save(p);
        Map<String, Object> det = new LinkedHashMap<>();
        det.put("status", req.status().name());
        if (precoAntigo.compareTo(novoPreco) != 0) {
            det.put("precoAnterior", precoAntigo.toPlainString());
            det.put("precoNovo", novoPreco.toPlainString());
        }
        audit.recordCurrent("PRODUTO_ATUALIZADO", "produto", id, det);
        return ProdutoResponse.of(p);
    }

    @Transactional
    public void excluirProduto(UUID id) {
        Produto p = carregarProduto(id);
        p.excluir(clock.instant());
        produtos.save(p);
        audit.recordCurrent("PRODUTO_EXCLUIDO", "produto", id, null);
    }

    @Transactional
    public ProdutoResponse ajustarEstoque(UUID id, int delta, String motivo) {
        UUID tenantId = CurrentUser.tenantId();
        carregarProduto(id);
        if (delta == 0) {
            throw ApiException.unprocessable("ajuste_zero", "O ajuste nao pode ser zero");
        }
        if (produtos.ajustarEstoque(id, tenantId, delta) == 0) {
            throw ApiException.conflict("estoque_insuficiente", "O ajuste deixaria o estoque negativo");
        }
        audit.recordCurrent("ESTOQUE_AJUSTADO", "produto", id, Map.of("delta", delta, "motivo", motivo));
        return ProdutoResponse.of(carregarProduto(id));
    }

    private Produto carregarProduto(UUID id) {
        return produtos.findByIdAndTenantId(id, CurrentUser.tenantId())
                .orElseThrow(() -> ApiException.notFound("Produto nao encontrado"));
    }

    private Categoria categoriaDoTenant(UUID categoriaId, UUID tenantId) {
        return categorias.findByIdAndTenantId(categoriaId, tenantId)
                .orElseThrow(() -> ApiException.unprocessable("categoria_invalida", "Categoria inexistente"));
    }
}
