package app.plataforma.cliente;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ClienteRepository extends Repository<Cliente, UUID>, JpaSpecificationExecutor<Cliente> {
    interface IdNome {
        UUID getId();

        String getNome();
    }

    Cliente save(Cliente cliente);

    Optional<Cliente> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndCpfCnpj(UUID tenantId, String cpfCnpj);

    boolean existsByTenantIdAndCpfCnpjAndIdNot(UUID tenantId, String cpfCnpj, UUID id);

    long countByTenantId(UUID tenantId);

    /** Nomes por id, inclusive de clientes excluidos logicamente (historico de vendas preserva o nome). */
    @Query(value = "select c.id as id, c.nome as nome from cliente c where c.tenant_id = :tenant and c.id in (:ids)",
            nativeQuery = true)
    List<IdNome> nomesPorIds(@Param("tenant") UUID tenant, @Param("ids") Collection<UUID> ids);
}
