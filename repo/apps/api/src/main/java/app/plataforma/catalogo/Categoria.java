package app.plataforma.catalogo;

import app.plataforma.common.Auditable;
import app.plataforma.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "categoria")
@SQLRestriction("deleted_at is null")
public class Categoria extends Auditable {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;
    @Column(nullable = false) private String nome;
    private String descricao;
    private String icone;
    @Column(name = "deleted_at") private Instant deletedAt;

    protected Categoria() {}

    public Categoria(UUID tenantId, String nome, String descricao, String icone) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        this.nome = nome;
        this.descricao = descricao;
        this.icone = icone;
    }

    public void atualizar(String nome, String descricao, String icone) {
        this.nome = nome;
        this.descricao = descricao;
        this.icone = icone;
    }

    public void excluir(Instant quando) { this.deletedAt = quando; }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
    public String getIcone() { return icone; }
}
