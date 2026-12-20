package app.plataforma.tenant;

import app.plataforma.common.Auditable;
import app.plataforma.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "empresa")
public class Empresa extends Auditable {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;
    @Column(name = "razao_social", nullable = false) private String razaoSocial;
    private String cnpj;

    protected Empresa() {}

    public Empresa(UUID tenantId, String razaoSocial) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        this.razaoSocial = razaoSocial;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getRazaoSocial() { return razaoSocial; }
    public String getCnpj() { return cnpj; }
}
