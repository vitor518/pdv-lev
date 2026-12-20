package app.plataforma.tenant;

import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface EmpresaRepository extends Repository<Empresa, UUID> {
    Empresa save(Empresa empresa);
}
