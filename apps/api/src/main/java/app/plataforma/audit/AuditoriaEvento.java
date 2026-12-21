package app.plataforma.audit;

import app.plataforma.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Evento de auditoria imutavel (o banco bloqueia UPDATE/DELETE por trigger). */
@Entity
@Table(name = "auditoria_evento")
public class AuditoriaEvento {
    @Id private UUID id;
    @Column(name = "tenant_id", updatable = false) private UUID tenantId;
    @Column(name = "ator_id", updatable = false) private UUID atorId;
    @Column(nullable = false, updatable = false) private String acao;
    @Column(updatable = false) private String entidade;
    @Column(name = "entidade_id", updatable = false) private String entidadeId;
    @Column(updatable = false) private String detalhes;
    @Column(updatable = false) private String ip;
    @Column(name = "request_id", updatable = false) private String requestId;
    @Column(name = "ocorrido_em", nullable = false, updatable = false) private Instant ocorridoEm;

    protected AuditoriaEvento() {}

    public AuditoriaEvento(UUID tenantId, UUID atorId, String acao, String entidade, String entidadeId,
                           String detalhes, String ip, String requestId, Instant ocorridoEm) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        this.atorId = atorId;
        this.acao = acao;
        this.entidade = entidade;
        this.entidadeId = entidadeId;
        this.detalhes = detalhes;
        this.ip = ip;
        this.requestId = requestId;
        this.ocorridoEm = ocorridoEm;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getAtorId() { return atorId; }
    public String getAcao() { return acao; }
    public String getEntidade() { return entidade; }
    public String getEntidadeId() { return entidadeId; }
    public String getDetalhes() { return detalhes; }
    public String getIp() { return ip; }
    public String getRequestId() { return requestId; }
    public Instant getOcorridoEm() { return ocorridoEm; }
}
