package app.plataforma.tenant;

import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UnidadeRepository extends Repository<Unidade, UUID> {
    Unidade save(Unidade unidade);
}
