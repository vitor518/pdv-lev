package app.plataforma.iam;

import app.plataforma.audit.AuditService;
import app.plataforma.common.ApiException;
import app.plataforma.security.AuthenticatedPrincipal;
import app.plataforma.security.CurrentUser;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final PapelRepository papeis;
    private final SessaoRefreshRepository sessoes;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final AuthService authService;
    private final Clock clock;

    public UsuarioService(UsuarioRepository usuarios, PapelRepository papeis, SessaoRefreshRepository sessoes,
                          PasswordEncoder encoder, AuditService audit, AuthService authService, Clock clock) {
        this.usuarios = usuarios;
        this.papeis = papeis;
        this.sessoes = sessoes;
        this.encoder = encoder;
        this.audit = audit;
        this.authService = authService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UsuarioResumo perfil() {
        return authService.resumo(carregar(CurrentUser.userId()));
    }

    @Transactional
    public UsuarioResumo atualizarPerfil(String nome) {
        Usuario u = carregar(CurrentUser.userId());
        u.setNome(nome.trim());
        usuarios.save(u);
        audit.recordCurrent("PERFIL_ATUALIZADO", "usuario", u.getId(), null);
        return authService.resumo(u);
    }

    /** Troca a propria senha e encerra todas as sessoes (o cliente deve autenticar novamente). */
    @Transactional
    public void trocarSenha(String senhaAtual, String novaSenha) {
        Usuario u = carregar(CurrentUser.userId());
        if (!encoder.matches(senhaAtual, u.getSenhaHash())) {
            throw ApiException.unprocessable("senha_atual_incorreta", "Senha atual incorreta");
        }
        PasswordPolicy.validate(novaSenha, u.getEmail());
        u.setSenhaHash(encoder.encode(novaSenha));
        usuarios.save(u);
        sessoes.revogarTodasDoUsuario(u.getId(), clock.instant());
        audit.recordCurrent("SENHA_ALTERADA", "usuario", u.getId(), null);
    }

    @Transactional(readOnly = true)
    public List<UsuarioResumo> listar() {
        return usuarios.findByTenantIdOrderByNomeAsc(CurrentUser.tenantId()).stream().map(authService::resumo).toList();
    }

    @Transactional(readOnly = true)
    public List<Papel> listarPapeis() {
        return papeis.findByTenantIdOrderByNomeAsc(CurrentUser.tenantId());
    }

    @Transactional
    public UsuarioResumo criar(String nome, String emailRaw, String senha, UUID papelId) {
        AuthenticatedPrincipal me = CurrentUser.require();
        String email = AuthService.normalizeEmail(emailRaw);
        PasswordPolicy.validate(senha, email);
        if (usuarios.existsByEmail(email)) {
            throw ApiException.conflict("email_em_uso", "E-mail ja cadastrado");
        }
        Papel papel = papelPermitido(me, papelId);
        Usuario u = new Usuario(me.tenantId(), email, nome.trim(), encoder.encode(senha));
        u.getPapeis().add(papel);
        usuarios.save(u);
        audit.recordCurrent("USUARIO_CRIADO", "usuario", u.getId(), Map.of("papel", papel.getNome()));
        return authService.resumo(u);
    }

    @Transactional
    public UsuarioResumo atualizar(UUID id, Boolean ativo, UUID papelId) {
        AuthenticatedPrincipal me = CurrentUser.require();
        Usuario u = usuarios.findByIdAndTenantId(id, me.tenantId())
                .orElseThrow(() -> ApiException.notFound("Usuario nao encontrado"));
        if (ativo != null) {
            if (id.equals(me.userId()) && !ativo) {
                throw ApiException.unprocessable("auto_desativacao", "Voce nao pode desativar o proprio usuario");
            }
            u.setAtivo(ativo);
            if (!ativo) {
                sessoes.revogarTodasDoUsuario(u.getId(), clock.instant());
            }
        }
        if (papelId != null) {
            Papel novo = papelPermitido(me, papelId);
            // Impede que alguem altere um usuario com poderes superiores aos seus.
            if (!me.permissions().containsAll(u.permissoes())) {
                throw ApiException.forbidden("Usuario possui permissoes acima das suas");
            }
            u.getPapeis().clear();
            u.getPapeis().add(novo);
        }
        usuarios.save(u);
        audit.recordCurrent("USUARIO_ATUALIZADO", "usuario", u.getId(),
                Map.of("ativo", String.valueOf(ativo), "papelAlterado", String.valueOf(papelId != null)));
        return authService.resumo(u);
    }

    /** Anti-escalada de privilegio: so concede papeis cujas permissoes o proprio ator ja possui. */
    private Papel papelPermitido(AuthenticatedPrincipal me, UUID papelId) {
        Papel papel = papeis.findByIdAndTenantId(papelId, me.tenantId())
                .orElseThrow(() -> ApiException.unprocessable("papel_invalido", "Papel inexistente"));
        Set<String> exigidas = new HashSet<>(papel.getPermissoes());
        if (!me.permissions().containsAll(exigidas)) {
            throw ApiException.forbidden("Papel acima do seu nivel de acesso");
        }
        return papel;
    }

    private Usuario carregar(UUID id) {
        return usuarios.findByIdAndTenantId(id, CurrentUser.tenantId())
                .orElseThrow(() -> ApiException.notFound("Usuario nao encontrado"));
    }
}
