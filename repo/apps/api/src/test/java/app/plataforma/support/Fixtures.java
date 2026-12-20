package app.plataforma.support;

import app.plataforma.iam.Papel;
import app.plataforma.iam.PapelRepository;
import app.plataforma.iam.Usuario;
import app.plataforma.iam.UsuarioRepository;
import app.plataforma.tenant.TenantProvisioningService;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class Fixtures {
    public static final String PASSWORD = "Senha-Forte-123";

    public record TenantCtx(UUID tenantId, String ownerEmail) {}

    private final TenantProvisioningService provisioning;
    private final UsuarioRepository usuarios;
    private final PapelRepository papeis;
    private final PasswordEncoder encoder;

    public Fixtures(TenantProvisioningService provisioning, UsuarioRepository usuarios, PapelRepository papeis,
                    PasswordEncoder encoder) {
        this.provisioning = provisioning;
        this.usuarios = usuarios;
        this.papeis = papeis;
        this.encoder = encoder;
    }

    public TenantCtx novoTenant(String nome) {
        String email = "owner-" + UUID.randomUUID() + "@teste.com";
        UUID id = provisioning.provision(nome, "Dono", email, PASSWORD);
        return new TenantCtx(id, email);
    }

    /** Cria usuario com o papel padrao informado (ex.: DefaultRoles.CAIXA). */
    public String novoUsuario(UUID tenantId, String papelNome) {
        String email = "u-" + UUID.randomUUID() + "@teste.com";
        Papel papel = papeis.findByTenantIdAndNome(tenantId, papelNome).orElseThrow();
        Usuario u = new Usuario(tenantId, email, "Teste " + papelNome, encoder.encode(PASSWORD));
        u.getPapeis().add(papel);
        usuarios.save(u);
        return email;
    }
}
