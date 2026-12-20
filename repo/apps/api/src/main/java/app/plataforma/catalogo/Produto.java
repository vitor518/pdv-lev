package app.plataforma.catalogo;

import app.plataforma.common.Auditable;
import app.plataforma.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.SQLRestriction;

/**
 * Produto de venda. Na Fase 0 o saldo ainda fica aqui (quantidadeEstoque) e so muda por operacoes
 * atomicas no repositorio (venda, cancelamento, ajuste). Fase 1 substitui por ledger de insumos (BACKLOG E-02).
 */
@Entity
@Table(name = "produto")
@SQLRestriction("deleted_at is null")
public class Produto extends Auditable {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(nullable = false) private String nome;
    private String descricao;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal preco;

    @Column(name = "estoque_qtd", nullable = false, insertable = true, updatable = false)
    private int quantidadeEstoque;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusProduto status;

    @Column(name = "deleted_at") private Instant deletedAt;

    protected Produto() {}

    public Produto(UUID tenantId, Categoria categoria, String nome, String descricao, BigDecimal preco,
                   int quantidadeInicial, StatusProduto status) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        this.categoria = categoria;
        this.nome = nome;
        this.descricao = descricao;
        this.preco = preco;
        this.quantidadeEstoque = quantidadeInicial;
        this.status = status;
    }

    public void atualizar(String nome, String descricao, BigDecimal preco, Categoria categoria, StatusProduto status) {
        this.nome = nome;
        this.descricao = descricao;
        this.preco = preco;
        this.categoria = categoria;
        this.status = status;
    }

    public void excluir(Instant quando) { this.deletedAt = quando; }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public Categoria getCategoria() { return categoria; }
    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
    public BigDecimal getPreco() { return preco; }
    public int getQuantidadeEstoque() { return quantidadeEstoque; }
    public StatusProduto getStatus() { return status; }
}
