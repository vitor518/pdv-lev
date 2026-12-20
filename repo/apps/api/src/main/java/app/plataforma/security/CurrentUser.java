package app.plataforma.security;

import java.util.UUID;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {
    private CurrentUser() {}

    public static AuthenticatedPrincipal require() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof AuthenticatedPrincipal p) {
            return p;
        }
        throw new AuthenticationCredentialsNotFoundException("Sem usuario autenticado");
    }

    public static UUID tenantId() {
        return require().tenantId();
    }

    public static UUID userId() {
        return require().userId();
    }

    public static UUID userIdOrNull() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof AuthenticatedPrincipal p ? p.userId() : null;
    }

    public static UUID tenantIdOrNull() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof AuthenticatedPrincipal p ? p.tenantId() : null;
    }
}
