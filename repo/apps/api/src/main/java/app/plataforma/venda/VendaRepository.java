package app.plataforma.venda;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface VendaRepository extends Repository<Venda, UUID> {
    Venda save(Venda venda);

    @EntityGraph(attributePaths = "itens")
    Optional<Venda> findByIdAndTenantId(UUID id, UUID tenantId);

    @EntityGraph(attributePaths = "itens")
    Optional<Venda> findByTenantIdAndOperationId(UUID tenantId, UUID operationId);

    /** Lock para cancelar: impede cancelamento duplicado concorrente (e dupla devolucao ao estoque). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venda v where v.id = :id and v.tenantId = :tenant")
    Optional<Venda> findParaCancelar(@Param("id") UUID id, @Param("tenant") UUID tenant);

    Page<Venda> findByTenantIdAndDataGreaterThanEqualAndDataLessThan(UUID tenantId, Instant inicio, Instant fim,
                                                                       Pageable pageable);

    long countByTenantIdAndStatusAndDataGreaterThanEqualAndDataLessThan(UUID tenantId, StatusVenda status,
                                                                         Instant inicio, Instant fim);

    @Query("select sum(v.total) from Venda v where v.tenantId = :tenant and v.status = :status "
            + "and v.data >= :inicio and v.data < :fim")
    BigDecimal somaTotal(@Param("tenant") UUID tenant, @Param("status") StatusVenda status,
                         @Param("inicio") Instant inicio, @Param("fim") Instant fim);
}
