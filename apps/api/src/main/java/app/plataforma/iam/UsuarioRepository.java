package app.plataforma.iam;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends Repository<Usuario, UUID> {
    Usuario save(Usuario usuario);

    /** Unica busca entre tenants: usada apenas no login (e-mail unico na plataforma, ADR-014). */
    @EntityGraph(attributePaths = "papeis")
    Optional<Usuario> findByEmail(String email);

    @EntityGraph(attributePaths = "papeis")
    Optional<Usuario> findByIdAndTenantId(UUID id, UUID tenantId);

    @EntityGraph(attributePaths = "papeis")
    List<Usuario> findByTenantIdOrderByNomeAsc(UUID tenantId);

    boolean existsByEmail(String email);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "update usuario set "
            + "failed_attempts = case when failed_attempts + 1 >= :max then 0 else failed_attempts + 1 end, "
            + "locked_until = case when failed_attempts + 1 >= :max then :lockUntil else locked_until end "
            + "where id = :id", nativeQuery = true)
    int registrarFalha(@Param("id") UUID id, @Param("max") int max, @Param("lockUntil") Instant lockUntil);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "update usuario set failed_attempts = 0, locked_until = null, last_login_at = :now where id = :id",
            nativeQuery = true)
    int registrarSucesso(@Param("id") UUID id, @Param("now") Instant now);
}
