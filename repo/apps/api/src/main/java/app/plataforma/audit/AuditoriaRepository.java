package app.plataforma.audit;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface AuditoriaRepository extends Repository<AuditoriaEvento, UUID> {
    AuditoriaEvento save(AuditoriaEvento evento);

    Page<AuditoriaEvento> findByTenantId(UUID tenantId, Pageable pageable);

    Page<AuditoriaEvento> findByTenantIdAndAcao(UUID tenantId, String acao, Pageable pageable);
}
