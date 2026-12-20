package app.plataforma.iam;

import app.plataforma.common.Auditable;
import app.plataforma.common.UuidV7;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "papel")
public class Papel extends Auditable {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;
    @Column(nullable = false) private String nome;
    @Column(nullable = false) private boolean sistema;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "papel_permissao", joinColumns = @JoinColumn(name = "papel_id"))
    @Column(name = "permissao", nullable = false)
    private Set<String> permissoes = new HashSet<>();

    protected Papel() {}

    public Papel(UUID tenantId, String nome, boolean sistema, Set<String> permissoes) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        this.nome = nome;
        this.sistema = sistema;
        this.permissoes = new HashSet<>(permissoes);
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getNome() { return nome; }
    public boolean isSistema() { return sistema; }
    public Set<String> getPermissoes() { return permissoes; }
}
