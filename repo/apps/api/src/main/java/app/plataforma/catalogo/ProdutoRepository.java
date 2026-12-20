package app.plataforma.catalogo;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends Repository<Produto, UUID>, JpaSpecificationExecutor<Produto> {
    Produto save(Produto produto);

    Optional<Produto> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndCategoriaId(UUID tenantId, UUID categoriaId);

    long countByTenantIdAndStatus(UUID tenantId, StatusProduto status);

    long countByTenantIdAndStatusAndQuantidadeEstoqueLessThan(UUID tenantId, StatusProduto status, int limite);

    /** Baixa atomica: so executa se houver saldo, o produto estiver ATIVO e pertencer ao tenant. Retorna 0 caso contrario. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "update produto set estoque_qtd = estoque_qtd - :n, updated_at = now() "
            + "where id = :id and tenant_id = :tenant and estoque_qtd >= :n and status = 'ATIVO' and deleted_at is null",
            nativeQuery = true)
    int baixarEstoque(@Param("id") UUID id, @Param("tenant") UUID tenant, @Param("n") int n);

    /** Devolucao ao estoque (cancelamento de venda). Vale tambem para produto excluido logicamente. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "update produto set estoque_qtd = estoque_qtd + :n, updated_at = now() "
            + "where id = :id and tenant_id = :tenant", nativeQuery = true)
    int reporEstoque(@Param("id") UUID id, @Param("tenant") UUID tenant, @Param("n") int n);

    /** Ajuste manual (+/-) sem permitir saldo negativo. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "update produto set estoque_qtd = estoque_qtd + :delta, updated_at = now() "
            + "where id = :id and tenant_id = :tenant and estoque_qtd + :delta >= 0 and deleted_at is null",
            nativeQuery = true)
    int ajustarEstoque(@Param("id") UUID id, @Param("tenant") UUID tenant, @Param("delta") int delta);
}
