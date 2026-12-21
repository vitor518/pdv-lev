package app.plataforma.security;

import java.util.Set;
import java.util.UUID;

/** Identidade autenticada. O tenant SEMPRE vem daqui, nunca do corpo/URL da requisicao. */
public record AuthenticatedPrincipal(UUID userId, UUID tenantId, Set<String> permissions) {
    public boolean has(String permission) {
        return permissions.contains(permission);
    }
}
