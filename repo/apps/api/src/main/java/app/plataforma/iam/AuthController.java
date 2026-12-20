package app.plataforma.iam;

import app.plataforma.common.ApiException;
import app.plataforma.config.AppProperties;
import app.plataforma.security.CurrentUser;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Autenticacao. O refresh token viaja em cookie HttpOnly (web) ou no corpo (dispositivos).
 * O access token e devolvido no corpo e deve ficar apenas em memoria no cliente.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    public record LoginRequest(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 128) String senha) {}

    public record RefreshRequest(@Size(max = 200) String refreshToken) {}

    public record AuthResponse(String accessToken, String tokenType, long expiresIn, UsuarioResumo usuario,
                               String refreshToken) {}

    private final AuthService auth;
    private final AppProperties props;

    public AuthController(AuthService auth, AppProperties props) {
        this.auth = auth;
        this.props = props;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        AuthService.Tokens t = auth.login(req.email(), req.senha(), http.getHeader(HttpHeaders.USER_AGENT));
        return respond(t, http);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@RequestBody(required = false) @Valid RefreshRequest body,
                                                HttpServletRequest http) {
        String token = body != null ? body.refreshToken() : null;
        if (token == null || token.isBlank()) {
            requireAllowedOrigin(http); // fluxo por cookie: protege contra requisicao entre sites
            token = cookieValue(http);
        }
        AuthService.Tokens t = auth.refresh(token, http.getHeader(HttpHeaders.USER_AGENT));
        return respond(t, http);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) @Valid RefreshRequest body,
                                       HttpServletRequest http) {
        String token = body != null ? body.refreshToken() : null;
        if (token == null || token.isBlank()) {
            token = cookieValue(http);
        }
        auth.logout(token);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString()).build();
    }

    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll() {
        auth.logoutAll(CurrentUser.userId(), CurrentUser.tenantId());
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString()).build();
    }

    private ResponseEntity<AuthResponse> respond(AuthService.Tokens t, HttpServletRequest http) {
        // O corpo so devolve o refresh token a clientes que nao usam cookie (dispositivos): cabecalho X-Client-Type.
        boolean device = "device".equalsIgnoreCase(http.getHeader("X-Client-Type"));
        AuthResponse body = new AuthResponse(t.accessToken(), "Bearer", t.expiresIn(), t.usuario(),
                device ? t.refreshToken() : null);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(t.refreshToken(), props.refresh().ttl()).toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(body);
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        AppProperties.Refresh r = props.refresh();
        return ResponseCookie.from(r.cookieName(), value)
                .httpOnly(true)
                .secure(r.cookieSecure())
                .sameSite(r.cookieSameSite())
                .path(r.cookiePath())
                .maxAge(maxAge)
                .build();
    }

    private String cookieValue(HttpServletRequest http) {
        Cookie[] cookies = http.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (props.refresh().cookieName().equals(c.getName())) {
                return c.getValue();
            }
        }
        return null;
    }

    private void requireAllowedOrigin(HttpServletRequest http) {
        String origin = http.getHeader(HttpHeaders.ORIGIN);
        if (origin != null && !props.cors().origins().contains(origin)) {
            throw ApiException.forbidden("Origem nao permitida");
        }
    }
}
