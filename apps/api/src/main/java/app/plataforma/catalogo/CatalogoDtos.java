package app.plataforma.catalogo;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** DTOs do catalogo (contrato em packages/api/openapi.yaml). */
public final class CatalogoDtos {
    private CatalogoDtos() {}

    public record CategoriaRequest(@NotBlank @Size(max = 100) String nome,
                                   @Size(max = 500) String descricao,
                                   @Size(max = 50) String icone) {}

    public record CategoriaResponse(UUID id, String nome, String descricao, String icone,
                                    Instant createdAt, Instant updatedAt) {
        static CategoriaResponse of(Categoria c) {
            return new CategoriaResponse(c.getId(), c.getNome(), c.getDescricao(), c.getIcone(),
                    c.getCreatedAt(), c.getUpdatedAt());
        }
    }

    public record CategoriaResumo(UUID id, String nome) {}

    public record ProdutoCreateRequest(
            @NotBlank @Size(max = 150) String nome,
            @Size(max = 1000) String descricao,
            @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal preco,
            @NotNull @Min(0) @Max(1_000_000) Integer quantidadeEstoque,
            @NotNull UUID categoriaId,
            StatusProduto status) {}

    /** O saldo de estoque NAO e alterado aqui: use o ajuste de estoque (evita sobrescrever vendas concorrentes). */
    public record ProdutoUpdateRequest(
            @NotBlank @Size(max = 150) String nome,
            @Size(max = 1000) String descricao,
            @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal preco,
            @NotNull UUID categoriaId,
            @NotNull StatusProduto status) {}

    public record AjusteEstoqueRequest(
            @NotNull @Min(-1_000_000) @Max(1_000_000) Integer delta,
            @NotBlank @Size(max = 200) String motivo) {}

    public record ProdutoResponse(UUID id, String nome, String descricao, BigDecimal preco, int quantidadeEstoque,
                                  UUID categoriaId, CategoriaResumo categoria, StatusProduto status,
                                  Instant createdAt, Instant updatedAt) {
        static ProdutoResponse of(Produto p) {
            Categoria c = p.getCategoria();
            return new ProdutoResponse(p.getId(), p.getNome(), p.getDescricao(), p.getPreco(),
                    p.getQuantidadeEstoque(), c.getId(), new CategoriaResumo(c.getId(), c.getNome()), p.getStatus(),
                    p.getCreatedAt(), p.getUpdatedAt());
        }
    }
}
