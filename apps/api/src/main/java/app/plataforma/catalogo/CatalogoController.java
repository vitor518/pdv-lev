package app.plataforma.catalogo;

import static app.plataforma.catalogo.CatalogoDtos.*;

import app.plataforma.common.PageRequests;
import app.plataforma.common.PageResponse;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CatalogoController {
    private static final Map<String, String> SORTS =
            Map.of("nome", "nome", "preco", "preco", "createdAt", "createdAt", "quantidadeEstoque", "quantidadeEstoque");

    private final CatalogoService service;

    public CatalogoController(CatalogoService service) {
        this.service = service;
    }

    @GetMapping("/categorias")
    @PreAuthorize("hasAuthority('catalogo:ler')")
    public List<CategoriaResponse> categorias() {
        return service.listarCategorias();
    }

    @PostMapping("/categorias")
    @PreAuthorize("hasAuthority('catalogo:editar')")
    public ResponseEntity<CategoriaResponse> criarCategoria(@Valid @RequestBody CategoriaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criarCategoria(req));
    }

    @PutMapping("/categorias/{id}")
    @PreAuthorize("hasAuthority('catalogo:editar')")
    public CategoriaResponse atualizarCategoria(@PathVariable UUID id, @Valid @RequestBody CategoriaRequest req) {
        return service.atualizarCategoria(id, req);
    }

    @DeleteMapping("/categorias/{id}")
    @PreAuthorize("hasAuthority('catalogo:editar')")
    public ResponseEntity<Void> excluirCategoria(@PathVariable UUID id) {
        service.excluirCategoria(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/produtos")
    @PreAuthorize("hasAuthority('catalogo:ler')")
    public PageResponse<ProdutoResponse> produtos(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) UUID categoriaId,
            @RequestParam(required = false) StatusProduto status,
            @RequestParam(required = false) BigDecimal precoMin,
            @RequestParam(required = false) BigDecimal precoMax,
            @RequestParam(defaultValue = "false") boolean estoqueBaixo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return service.listarProdutos(nome, categoriaId, status, precoMin, precoMax, estoqueBaixo,
                PageRequests.of(page, size, sort, SORTS, "nome"));
    }

    @GetMapping("/produtos/{id}")
    @PreAuthorize("hasAuthority('catalogo:ler')")
    public ProdutoResponse produto(@PathVariable UUID id) {
        return service.buscarProduto(id);
    }

    @PostMapping("/produtos")
    @PreAuthorize("hasAuthority('catalogo:editar')")
    public ResponseEntity<ProdutoResponse> criarProduto(@Valid @RequestBody ProdutoCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criarProduto(req));
    }

    @PutMapping("/produtos/{id}")
    @PreAuthorize("hasAuthority('catalogo:editar')")
    public ProdutoResponse atualizarProduto(@PathVariable UUID id, @Valid @RequestBody ProdutoUpdateRequest req) {
        return service.atualizarProduto(id, req);
    }

    @DeleteMapping("/produtos/{id}")
    @PreAuthorize("hasAuthority('catalogo:editar')")
    public ResponseEntity<Void> excluirProduto(@PathVariable UUID id) {
        service.excluirProduto(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/produtos/{id}/estoque/ajuste")
    @PreAuthorize("hasAuthority('estoque:movimentar')")
    public ProdutoResponse ajustarEstoque(@PathVariable UUID id, @Valid @RequestBody AjusteEstoqueRequest req) {
        return service.ajustarEstoque(id, req.delta(), req.motivo());
    }
}
