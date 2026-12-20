package app.plataforma.security;

import app.plataforma.common.RequestIdFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Instanciado dentro da SecurityConfig (nao e @Component) para nao rodar fora da cadeia do Spring Security. */
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            Optional<AuthenticatedPrincipal> principal = jwtService.parse(header.substring(7).trim());
            if (principal.isPresent()) {
                AuthenticatedPrincipal p = principal.get();
                List<GrantedAuthority> authorities =
                        p.permissions().stream().map(c -> (GrantedAuthority) new SimpleGrantedAuthority(c)).toList();
                SecurityContextHolder.getContext()
                        .setAuthentication(new UsernamePasswordAuthenticationToken(p, null, authorities));
                MDC.put(RequestIdFilter.MDC_TENANT_ID, p.tenantId().toString());
                MDC.put(RequestIdFilter.MDC_USER_ID, p.userId().toString());
            }
        }
        chain.doFilter(request, response);
    }
}
