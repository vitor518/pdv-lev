package app.plataforma.catalogo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** Estende apenas Repository: nao expoe findById/findAll/deleteById sem tenant (isolamento garantido em compilacao). */
public interface CategoriaRepository extends Repository<Categoria, UUID> {
    Categoria save(Categoria categoria);

    Optional<Categoria> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Categoria> findByTenantIdOrderByNomeAsc(UUID tenantId);

    boolean existsByTenantIdAndNomeIgnoreCase(UUID tenantId, String nome);

    boolean existsByTenantIdAndNomeIgnoreCaseAndIdNot(UUID tenantId, String nome, UUID id);
}
