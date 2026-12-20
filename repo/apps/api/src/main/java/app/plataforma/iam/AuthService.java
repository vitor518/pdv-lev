package app.plataforma.iam;

import app.plataforma.audit.AuditService;
import app.plataforma.common.ApiException;
import app.plataforma.common.UuidV7;
import app.plataforma.config.AppProperties;
import app.plataforma.security.JwtService;
import app.plataforma.tenant.Tenant;
import app.plataforma.tenant.TenantRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Login, renovacao (refresh com rotacao e deteccao de reuso) e logout.
 * As falhas sao devolvidas como resultado (nao excecao) dentro da transacao para que contadores de
 * tentativas, revogacoes e auditoria sejam efetivamente gravados antes de responder o erro.
 */
@Service
public class AuthService {
    /** Janela em que o reuso de um refresh token e tratado como corrida do cliente, sem revogar a familia. */
    static final Duration REUSE_GRACE = Duration.ofSeconds(10);

    public record Tokens(String accessToken, long expiresIn, String refreshToken, UsuarioResumo usuario) {}

    private record Outcome(Tokens tokens) {
        static final Outcome FAILED = new Outcome(null);
    }

    private final UsuarioRepository usuarios;
    private final SessaoRefreshRepository sessoes;
    private final TenantRepository tenants;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final AuditService audit;
    private final AppProperties props;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final String dummyHash;

    public AuthService(UsuarioRepository usuarios, SessaoRefreshRepository sessoes, TenantRepository tenants,
                       PasswordEncoder encoder, JwtService jwt, AuditService audit, AppProperties props,
                       Clock clock, PlatformTransactionManager txManager) {
        this.usuarios = usuarios;
        this.sessoes = sessoes;
        this.tenants = tenants;
        this.encoder = encoder;
        this.jwt = jwt;
        this.audit = audit;
        this.props = props;
        this.clock = clock;
        this.tx = new TransactionTemplate(txManager);
        // Hash descartavel para igualar o tempo de resposta quando o e-mail nao existe (anti-enumeracao).
        this.dummyHash = encoder.encode(UuidV7.next().toString());
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public Tokens login(String emailRaw, String senha, String userAgent) {
        String email = normalizeEmail(emailRaw);
        Outcome outcome = tx.execute(status -> doLogin(email, senha, userAgent));
        if (outcome == null || outcome.tokens() == null) {
            throw ApiException.unauthorized("credenciais_invalidas", "E-mail ou senha invalidos");
        }
        return outcome.tokens();
    }

    private Outcome doLogin(String email, String senha, String userAgent) {
        Instant now = clock.instant();
        Optional<Usuario> found = usuarios.findByEmail(email);
        if (found.isEmpty()) {
            encoder.matches(senha, dummyHash);
            audit.record(null, null, "LOGIN_FALHA", "usuario", null, Map.of("motivo", "desconhecido"));
            return Outcome.FAILED;
        }
        Usuario u = found.get();
        boolean locked = u.getLockedUntil() != null && u.getLockedUntil().isAfter(now);
        if (!u.isAtivo() || locked) {
            encoder.matches(senha, dummyHash);
            audit.record(u.getTenantId(), u.getId(), "LOGIN_BLOQUEADO", "usuario", u.getId(),
                    Map.of("motivo", u.isAtivo() ? "conta_bloqueada" : "usuario_inativo"));
            return Outcome.FAILED;
        }
        if (!encoder.matches(senha, u.getSenhaHash())) {
            usuarios.registrarFalha(u.getId(), props.security().loginMaxFailures(),
                    now.plus(props.security().loginLockout()));
            audit.record(u.getTenantId(), u.getId(), "LOGIN_FALHA", "usuario", u.getId(), Map.of("motivo", "senha"));
            return Outcome.FAILED;
        }
        Tokens tokens = issue(u, UuidV7.next(), userAgent); // antes do update: ele limpa o contexto do Hibernate
        usuarios.registrarSucesso(u.getId(), now);
        audit.record(u.getTenantId(), u.getId(), "LOGIN_OK", "usuario", u.getId(), null);
        return new Outcome(tokens);
    }

    public Tokens refresh(String rawToken, String userAgent) {
        if (rawToken == null || rawToken.isBlank()) {
            throw ApiException.unauthorized("sessao_invalida", "Sessao invalida ou expirada");
        }
        Outcome outcome = tx.execute(status -> doRefresh(rawToken, userAgent));
        if (outcome == null || outcome.tokens() == null) {
            throw ApiException.unauthorized("sessao_invalida", "Sessao invalida ou expirada");
        }
        return outcome.tokens();
    }

    private Outcome doRefresh(String rawToken, String userAgent) {
        Instant now = clock.instant();
        Optional<SessaoRefresh> found = sessoes.findByTokenHash(TokenHasher.sha256Hex(rawToken));
        if (found.isEmpty()) {
            return Outcome.FAILED;
        }
        SessaoRefresh s = found.get();
        if (s.getRevogadoEm() != null || s.getExpiraEm().isBefore(now)) {
            return Outcome.FAILED;
        }
        if (s.getUsadoEm() != null) {
            if (Duration.between(s.getUsadoEm(), now).compareTo(REUSE_GRACE) <= 0) {
                return Outcome.FAILED; // corrida do proprio cliente: nao derruba a sessao
            }
            sessoes.revogarFamilia(s.getFamiliaId(), now);
            audit.record(s.getTenantId(), s.getUsuarioId(), "REFRESH_REUSO_DETECTADO", "usuario", s.getUsuarioId(), null);
            return Outcome.FAILED;
        }
        Optional<Usuario> user = usuarios.findByIdAndTenantId(s.getUsuarioId(), s.getTenantId());
        if (user.isEmpty() || !user.get().isAtivo()) {
            sessoes.revogarFamilia(s.getFamiliaId(), now);
            return Outcome.FAILED;
        }
        s.setUsadoEm(now);
        sessoes.save(s);
        return new Outcome(issue(user.get(), s.getFamiliaId(), userAgent));
    }

    /** Revoga a familia do token apresentado. Idempotente: token desconhecido nao e erro. */
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        tx.executeWithoutResult(status -> sessoes.findByTokenHash(TokenHasher.sha256Hex(rawToken)).ifPresent(s -> {
            sessoes.revogarFamilia(s.getFamiliaId(), clock.instant());
            audit.record(s.getTenantId(), s.getUsuarioId(), "LOGOUT", "usuario", s.getUsuarioId(), null);
        }));
    }

    public void logoutAll(UUID usuarioId, UUID tenantId) {
        tx.executeWithoutResult(status -> {
            sessoes.revogarTodasDoUsuario(usuarioId, clock.instant());
            audit.record(tenantId, usuarioId, "LOGOUT_TODOS", "usuario", usuarioId, null);
        });
    }

    private Tokens issue(Usuario u, UUID familia, String userAgent) {
        Instant now = clock.instant();
        Set<String> perms = u.permissoes();
        String access = jwt.issueAccessToken(u.getId(), u.getTenantId(), perms);
        String refresh = TokenHasher.randomToken();
        sessoes.save(new SessaoRefresh(UuidV7.next(), u.getId(), u.getTenantId(), familia,
                TokenHasher.sha256Hex(refresh), now, now.plus(props.refresh().ttl()), null,
                userAgent == null ? null : userAgent.substring(0, Math.min(300, userAgent.length()))));
        return new Tokens(access, jwt.accessTtlSeconds(), refresh, resumo(u));
    }

    UsuarioResumo resumo(Usuario u) {
        String empresa = tenants.findById(u.getTenantId()).map(Tenant::getNome).orElse("");
        List<String> papeis = u.getPapeis().stream().map(Papel::getNome).sorted().toList();
        List<String> perms = u.permissoes().stream().sorted(Comparator.naturalOrder()).toList();
        return new UsuarioResumo(u.getId(), u.getNome(), u.getEmail(), empresa, papeis, perms);
    }
}