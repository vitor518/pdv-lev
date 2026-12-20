package app.plataforma.tenant;

import app.plataforma.common.Auditable;
import app.plataforma.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "unidade")
public class Unidade extends Auditable {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;
    @Column(name = "empresa_id", nullable = false, updatable = false) private UUID empresaId;
    @Column(nullable = false) private String nome;
    @Column(name = "fuso_horario", nullable = false) private String fusoHorario;
    @Column(nullable = false) private boolean ativa = true;

    protected Unidade() {}

    public Unidade(UUID tenantId, UUID empresaId, String nome, String fusoHorario) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        this.empresaId = empresaId;
        this.nome = nome;
        this.fusoHorario = fusoHorario;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getNome() { return nome; }
    public String getFusoHorario() { return fusoHorario; }
    public boolean isAtiva() { return ativa; }
}
