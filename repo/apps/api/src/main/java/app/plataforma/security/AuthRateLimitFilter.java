package app.plataforma.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/** Limita tentativas por IP nos endpoints de autenticacao (complementa o bloqueio por conta no banco). */
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private final FixedWindowRateLimiter limiter;
    private final JsonSecurityHandlers handlers;

    public AuthRateLimitFilter(int perMinute, JsonSecurityHandlers handlers) {
        this.limiter = new FixedWindowRateLimiter(perMinute, 60_000);
        this.handlers = handlers;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equals(request.getMethod()) && request.getRequestURI().startsWith("/api/v1/auth/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!limiter.tryAcquire(request.getRemoteAddr())) {
            response.setHeader("Retry-After", "60");
            handlers.write(response, HttpStatus.TOO_MANY_REQUESTS, "muitas_tentativas",
                    "Muitas tentativas. Aguarde um minuto e tente novamente.");
            return;
        }
        chain.doFilter(request, response);
    }
}
