package app.plataforma.audit;

import app.plataforma.common.PageRequests;
import app.plataforma.common.PageResponse;
import app.plataforma.security.CurrentUser;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auditoria")
public class AuditoriaController {
    public record AuditoriaResponse(UUID id, String acao, String entidade, String entidadeId, UUID atorId,
                                    String detalhes, String ip, String requestId, Instant ocorridoEm) {}

    private final AuditoriaRepository repository;

    public AuditoriaController(AuditoriaRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('auditoria:ler')")
    public PageResponse<AuditoriaResponse> listar(
            @RequestParam(required = false) String acao,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequests.of(page, size, "ocorridoEm,desc", Map.of("ocorridoEm", "ocorridoEm"), "ocorridoEm");
        UUID tenantId = CurrentUser.tenantId();
        Page<AuditoriaEvento> result = acao == null || acao.isBlank()
                ? repository.findByTenantId(tenantId, pageable)
                : repository.findByTenantIdAndAcao(tenantId, acao, pageable);
        return PageResponse.of(result, e -> new AuditoriaResponse(e.getId(), e.getAcao(), e.getEntidade(),
                e.getEntidadeId(), e.getAtorId(), e.getDetalhes(), e.getIp(), e.getRequestId(), e.getOcorridoEm()));
    }
}
