package app.plataforma.cliente;

import app.plataforma.common.Auditable;
import app.plataforma.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.SQLRestriction;

/** Dado pessoal (LGPD). Cifra do CPF/CNPJ e fluxo de exportacao/exclusao do titular: BACKLOG C-05. */
@Entity
@Table(name = "cliente")
@SQLRestriction("deleted_at is null")
public class Cliente extends Auditable {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;
    @Column(nullable = false) private String nome;
    @Column(name = "cpf_cnpj") private String cpfCnpj;
    private String telefone;
    private String email;
    private String endereco;
    @Column(name = "deleted_at") private Instant deletedAt;

    protected Cliente() {}

    public Cliente(UUID tenantId, String nome, String cpfCnpj, String telefone, String email, String endereco) {
        this.id = UuidV7.next();
        this.tenantId = tenantId;
        atualizar(nome, cpfCnpj, telefone, email, endereco);
    }

    public final void atualizar(String nome, String cpfCnpj, String telefone, String email, String endereco) {
        this.nome = nome;
        this.cpfCnpj = cpfCnpj;
        this.telefone = telefone;
        this.email = email;
        this.endereco = endereco;
    }

    public void excluir(Instant quando) { this.deletedAt = quando; }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getNome() { return nome; }
    public String getCpfCnpj() { return cpfCnpj; }
    public String getTelefone() { return telefone; }
    public String getEmail() { return email; }
    public String getEndereco() { return endereco; }
}
