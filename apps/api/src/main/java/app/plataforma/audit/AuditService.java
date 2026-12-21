package app.plataforma.audit;

import app.plataforma.common.RequestIdFilter;
import app.plataforma.security.AuthenticatedPrincipal;
import app.plataforma.security.CurrentUser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Registra eventos sensiveis. Participa da transacao do chamador: se a operacao de negocio
 * falhar, o evento correspondente tambem nao e gravado (so ha evento do que de fato aconteceu).
 * NUNCA passe senhas, tokens ou dados de cartao em "detalhes".
 */
@Service
public class AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditoriaRepository repository;
    private final ObjectMapper mapper;
    private final Clock clock;

    public AuditService(AuditoriaRepository repository, ObjectMapper mapper, Clock clock) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    public void record(UUID tenantId, UUID atorId, String acao, String entidade, Object entidadeId,
                       Map<String, Object> detalhes) {
        String json = null;
        if (detalhes != null && !detalhes.isEmpty()) {
            try {
                json = mapper.writeValueAsString(detalhes);
            } catch (JsonProcessingException e) {
                log.warn("Falha ao serializar detalhes de auditoria ({})", acao);
            }
        }
        repository.save(new AuditoriaEvento(tenantId, atorId, acao, entidade,
                entidadeId == null ? null : entidadeId.toString(), json, currentIp(),
                MDC.get(RequestIdFilter.MDC_REQUEST_ID), clock.instant()));
    }

    /** Usa o usuario/tenant autenticado. */
    public void recordCurrent(String acao, String entidade, Object entidadeId, Map<String, Object> detalhes) {
        AuthenticatedPrincipal p = CurrentUser.require();
        record(p.tenantId(), p.userId(), acao, entidade, entidadeId, detalhes);
    }

    private static String currentIp() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) {
            HttpServletRequest req = sra.getRequest();
            return req.getRemoteAddr();
        }
        return null;
    }
}
