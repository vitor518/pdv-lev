package app.plataforma.security;

import app.plataforma.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/** Emissao e validacao do access token (curto, sem estado). O refresh token e opaco e fica no banco. */
@Service
public class JwtService {
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final AppProperties props;
    private final Clock clock;

    public JwtService(AppProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
        byte[] raw;
        try {
            raw = Decoders.BASE64.decode(props.jwt().secret());
        } catch (RuntimeException e) {
            throw new IllegalStateException("APP_JWT_SECRET deve estar em Base64 (ex.: openssl rand -base64 48)");
        }
        if (raw.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("APP_JWT_SECRET precisa ter ao menos 32 bytes (openssl rand -base64 48)");
        }
        this.key = Keys.hmacShaKeyFor(raw);
    }

    public String issueAccessToken(UUID userId, UUID tenantId, Set<String> permissions) {
        Instant now = Instant.now(clock);
        return Jwts.builder()
                .issuer(props.jwt().issuer())
                .subject(userId.toString())
                .id(UUID.randomUUID().toString())
                .claim("tid", tenantId.toString())
                .claim("perms", permissions)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(props.jwt().accessTtl())))
                .signWith(key)
                .compact();
    }

    public long accessTtlSeconds() {
        return props.jwt().accessTtl().toSeconds();
    }

    /** Retorna vazio para qualquer token invalido, expirado ou adulterado. */
    public Optional<AuthenticatedPrincipal> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(props.jwt().issuer())
                    .clock(() -> Date.from(Instant.now(clock)))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Set<String> perms = new HashSet<>();
            Object raw = claims.get("perms");
            if (raw instanceof Iterable<?> it) {
                for (Object o : it) {
                    perms.add(String.valueOf(o));
                }
            }
            return Optional.of(new AuthenticatedPrincipal(
                    UUID.fromString(claims.getSubject()), UUID.fromString(claims.get("tid", String.class)), Set.copyOf(perms)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
