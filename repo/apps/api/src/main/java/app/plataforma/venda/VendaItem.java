package app.plataforma.venda;

import app.plataforma.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Guarda nome e preco no momento da venda (snapshot): mudancas posteriores no catalogo nao alteram o historico. */
@Entity
@Table(name = "venda_item")
public class VendaItem {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venda_id", nullable = false, updatable = false)
    private Venda venda;

    @Column(name = "produto_id", nullable = false, updatable = false) private UUID produtoId;
    @Column(name = "nome_snapshot", nullable = false, updatable = false) private String nomeSnapshot;
    @Column(nullable = false, updatable = false) private int qtd;
    @Column(name = "preco_unit", nullable = false, precision = 14, scale = 2, updatable = false) private BigDecimal precoUnit;

    protected VendaItem() {}

    public VendaItem(UUID tenantId, Venda venda, UUID produtoId, String nomeSnapshot, int qtd, BigDecimal precoUnit) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        this.venda = venda;
        this.produtoId = produtoId;
        this.nomeSnapshot = nomeSnapshot;
        this.qtd = qtd;
        this.precoUnit = precoUnit;
    }

    public BigDecimal subtotal() { return precoUnit.multiply(BigDecimal.valueOf(qtd)); }

    public UUID getProdutoId() { return produtoId; }
    public String getNomeSnapshot() { return nomeSnapshot; }
    public int getQtd() { return qtd; }
    public BigDecimal getPrecoUnit() { return precoUnit; }
}
