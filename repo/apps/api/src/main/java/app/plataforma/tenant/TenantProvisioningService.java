package app.plataforma.tenant;

import app.plataforma.audit.AuditService;
import app.plataforma.common.ApiException;
import app.plataforma.iam.AuthService;
import app.plataforma.iam.DefaultRoles;
import app.plataforma.iam.PasswordPolicy;
import app.plataforma.iam.Papel;
import app.plataforma.iam.PapelRepository;
import app.plataforma.iam.Permissao;
import app.plataforma.iam.Usuario;
import app.plataforma.iam.UsuarioRepository;
import java.text.Normalizer;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cria um tenant completo (empresa, unidade, papeis padrao e usuario proprietario). */
@Service
public class TenantProvisioningService {
    private final TenantRepository tenants;
    private final EmpresaRepository empresas;
    private final UnidadeRepository unidades;
    private final PapelRepository papeis;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final ZoneId zone;

    public TenantProvisioningService(TenantRepository tenants, EmpresaRepository empresas, UnidadeRepository unidades,
                                     PapelRepository papeis, UsuarioRepository usuarios, PasswordEncoder encoder,
                                     AuditService audit, ZoneId zone) {
        this.tenants = tenants;
        this.empresas = empresas;
        this.unidades = unidades;
        this.papeis = papeis;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.audit = audit;
        this.zone = zone;
    }

    @Transactional
    public UUID provision(String nomeTenant, String adminNome, String adminEmailRaw, String adminSenha) {
        String email = AuthService.normalizeEmail(adminEmailRaw);
        PasswordPolicy.validate(adminSenha, email);
        if (usuarios.existsByEmail(email)) {
            throw ApiException.conflict("email_em_uso", "E-mail ja cadastrado");
        }
        Tenant tenant = tenants.save(new Tenant(nomeTenant, uniqueSlug(nomeTenant)));
        Empresa empresa = empresas.save(new Empresa(tenant.getId(), nomeTenant));
        unidades.save(new Unidade(tenant.getId(), empresa.getId(), "Matriz", zone.getId()));

        Papel proprietario = null;
        for (Map.Entry<String, Set<Permissao>> e : DefaultRoles.all().entrySet()) {
            Papel p = papeis.save(new Papel(tenant.getId(), e.getKey(), true, DefaultRoles.codes(e.getValue())));
            if (DefaultRoles.PROPRIETARIO.equals(e.getKey())) {
                proprietario = p;
            }
        }
        Usuario admin = new Usuario(tenant.getId(), email, adminNome, encoder.encode(adminSenha));
        admin.getPapeis().add(proprietario);
        usuarios.save(admin);
        audit.record(tenant.getId(), admin.getId(), "TENANT_CRIADO", "tenant", tenant.getId(), Map.of("nome", nomeTenant));
        return tenant.getId();
    }

    private String uniqueSlug(String nome) {
        String base = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.isEmpty()) {
            base = "empresa";
        }
        String slug = base;
        int i = 2;
        while (tenants.existsBySlug(slug)) {
            slug = base + "-" + i++;
        }
        return slug;
    }
}
