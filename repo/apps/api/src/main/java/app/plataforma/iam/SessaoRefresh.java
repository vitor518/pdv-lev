package app.plataforma.iam;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Sessao de refresh com rotacao: cada token so pode ser usado uma vez; reuso revoga a familia inteira. */
@Entity
@Table(name = "sessao_refresh")
public class SessaoRefresh {
    @Id private UUID id;
    @Column(name = "usuario_id", nullable = false, updatable = false) private UUID usuarioId;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;
    @Column(name = "familia_id", nullable = false, updatable = false) private UUID familiaId;
    @Column(name = "token_hash", nullable = false, updatable = false) private String tokenHash;
    @Column(name = "criado_em", nullable = false, updatable = false) private Instant criadoEm;
    @Column(name = "expira_em", nullable = false, updatable = false) private Instant expiraEm;
    @Column(name = "usado_em") private Instant usadoEm;
    @Column(name = "revogado_em") private Instant revogadoEm;
    @Column(updatable = false) private String ip;
    @Column(name = "user_agent", updatable = false) private String userAgent;

    protected SessaoRefresh() {}

    public SessaoRefresh(UUID id, UUID usuarioId, UUID tenantId, UUID familiaId, String tokenHash,
                         Instant criadoEm, Instant expiraEm, String ip, String userAgent) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.tenantId = tenantId;
        this.familiaId = familiaId;
        this.tokenHash = tokenHash;
        this.criadoEm = criadoEm;
        this.expiraEm = expiraEm;
        this.ip = ip;
        this.userAgent = userAgent;
    }

    public UUID getUsuarioId() { return usuarioId; }
    public UUID getTenantId() { return tenantId; }
    public UUID getFamiliaId() { return familiaId; }
    public Instant getExpiraEm() { return expiraEm; }
    public Instant getUsadoEm() { return usadoEm; }
    public void setUsadoEm(Instant usadoEm) { this.usadoEm = usadoEm; }
    public Instant getRevogadoEm() { return revogadoEm; }
}
