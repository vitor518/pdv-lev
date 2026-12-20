package app.plataforma.iam;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface PapelRepository extends Repository<Papel, UUID> {
    Papel save(Papel papel);

    Optional<Papel> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Papel> findByTenantIdOrderByNomeAsc(UUID tenantId);

    Optional<Papel> findByTenantIdAndNome(UUID tenantId, String nome);

    List<Papel> findByIdInAndTenantId(Collection<UUID> ids, UUID tenantId);
}
