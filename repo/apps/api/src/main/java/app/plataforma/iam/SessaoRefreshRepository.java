package app.plataforma.iam;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface SessaoRefreshRepository extends Repository<SessaoRefresh, UUID> {
    SessaoRefresh save(SessaoRefresh sessao);

    /** Lock pessimista: duas renovacoes simultaneas do mesmo token nao passam juntas. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SessaoRefresh> findByTokenHash(String tokenHash);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update SessaoRefresh s set s.revogadoEm = :now where s.familiaId = :familia and s.revogadoEm is null")
    int revogarFamilia(@Param("familia") UUID familia, @Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update SessaoRefresh s set s.revogadoEm = :now where s.usuarioId = :usuario and s.revogadoEm is null")
    int revogarTodasDoUsuario(@Param("usuario") UUID usuario, @Param("now") Instant now);

    @Modifying
    @Query("delete from SessaoRefresh s where s.expiraEm < :limite")
    int apagarExpiradasAntesDe(@Param("limite") Instant limite);
}
