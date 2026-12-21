package app.plataforma.venda;

import app.plataforma.common.Auditable;
import app.plataforma.common.UuidV7;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Venda finalizada e imutavel: so pode ser cancelada (com motivo, autor e trilha de auditoria). */
@Entity
@Table(name = "venda")
public class Venda extends Auditable {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;
    @Column(nullable = false, updatable = false) private Instant data;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusVenda status;

    @Column(nullable = false, precision = 14, scale = 2, updatable = false) private BigDecimal total;
    @Column(name = "cliente_id", updatable = false) private UUID clienteId;

    @Enumerated(EnumType.STRING)
    @Column(name = "meio_pagamento_informado", updatable = false)
    private MeioPagamento meioPagamentoInformado;

    @Column(name = "operation_id", updatable = false) private UUID operationId;
    @Column(name = "cancelada_em") private Instant canceladaEm;
    @Column(name = "cancelada_por") private UUID canceladaPor;
    @Column(name = "motivo_cancelamento") private String motivoCancelamento;

    @OneToMany(mappedBy = "venda", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<VendaItem> itens = new ArrayList<>();

    protected Venda() {}

    public Venda(UUID tenantId, Instant data, UUID clienteId, MeioPagamento meio, UUID operationId) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        this.data = data;
        this.clienteId = clienteId;
        this.meioPagamentoInformado = meio;
        this.operationId = operationId;
        this.status = StatusVenda.FINALIZADA;
        this.total = BigDecimal.ZERO;
    }

    public void adicionarItem(VendaItem item) {
        itens.add(item);
        total = total.add(item.subtotal());
    }

    public void cancelar(Instant quando, UUID por, String motivo) {
        this.status = StatusVenda.CANCELADA;
        this.canceladaEm = quando;
        this.canceladaPor = por;
        this.motivoCancelamento = motivo;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public Instant getData() { return data; }
    public StatusVenda getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public UUID getClienteId() { return clienteId; }
    public MeioPagamento getMeioPagamentoInformado() { return meioPagamentoInformado; }
    public Instant getCanceladaEm() { return canceladaEm; }
    public String getMotivoCancelamento() { return motivoCancelamento; }
    public List<VendaItem> getItens() { return itens; }
}
