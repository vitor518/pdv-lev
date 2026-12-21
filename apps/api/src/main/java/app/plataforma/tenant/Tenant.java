package app.plataforma.tenant;

import app.plataforma.common.Auditable;
import app.plataforma.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "tenant")
public class Tenant extends Auditable {
    @Id private UUID id;
    @Column(nullable = false) private String nome;
    @Column(nullable = false, unique = true) private String slug;
    @Column(nullable = false) private String status;

    protected Tenant() {}

    public Tenant(String nome, String slug) {
        this.id = UuidV7.next();
        this.nome = nome;
        this.slug = slug;
        this.status = "ATIVO";
    }

    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public String getSlug() { return slug; }
    public String getStatus() { return status; }
}
