package app.plataforma.cliente;

import app.plataforma.audit.AuditService;
import app.plataforma.common.ApiException;
import app.plataforma.common.Documento;
import app.plataforma.common.CpfCnpj;
import app.plataforma.common.PageResponse;
import app.plataforma.security.AuthenticatedPrincipal;
import app.plataforma.security.CurrentUser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteService {
    public record ClienteRequest(
            @NotBlank @Size(max = 150) String nome,
            @CpfCnpj String cpfCnpj,
            @Pattern(regexp = "^[0-9()\\-\\s+]{8,20}$", message = "Telefone invalido") String telefone,
            @Email @Size(max = 254) String email,
            @Size(max = 300) String endereco) {}

    public record ClienteResponse(UUID id, String nome, String cpfCnpj, String telefone, String email,
                                  String endereco, Instant createdAt, Instant updatedAt) {}

    private final ClienteRepository clientes;
    private final AuditService audit;
    private final Clock clock;

    public ClienteService(ClienteRepository clientes, AuditService audit, Clock clock) {
        this.clientes = clientes;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<ClienteResponse> listar(String busca, Pageable pageable) {
        AuthenticatedPrincipal me = CurrentUser.require();
        Specification<Cliente> spec = (root, q, cb) -> cb.equal(root.get("tenantId"), me.tenantId());
        if (busca != null && !busca.isBlank()) {
            String t = busca.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            String like = "%" + t + "%";
            String doc = "%" + t.toUpperCase(Locale.ROOT).replaceAll("[.\\-/\\s]", "") + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("nome")), like, '\\'),
                    cb.like(cb.lower(cb.coalesce(root.<String>get("email"), "")), like, '\\'),
                    cb.like(cb.coalesce(root.<String>get("telefone"), ""), like, '\\'),
                    cb.like(cb.coalesce(root.<String>get("cpfCnpj"), ""), doc, '\\')));
        }
        return PageResponse.of(clientes.findAll(spec, pageable), c -> toResponse(c, me));
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(UUID id) {
        AuthenticatedPrincipal me = CurrentUser.require();
        return toResponse(carregar(id, me.tenantId()), me);
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest req) {
        AuthenticatedPrincipal me = CurrentUser.require();
        String doc = Documento.normalizar(req.cpfCnpj());
        if (doc != null && clientes.existsByTenantIdAndCpfCnpj(me.tenantId(), doc)) {
            throw ApiException.conflict("documento_duplicado", "Ja existe cliente com este CPF/CNPJ");
        }
        Cliente c = clientes.save(new Cliente(me.tenantId(), req.nome().trim(), doc, req.telefone(), req.email(), req.endereco()));
        audit.recordCurrent("CLIENTE_CRIADO", "cliente", c.getId(), null);
        return toResponse(c, me);
    }

    @Transactional
    public ClienteResponse atualizar(UUID id, ClienteRequest req) {
        AuthenticatedPrincipal me = CurrentUser.require();
        Cliente c = carregar(id, me.tenantId());
        String doc = Documento.normalizar(req.cpfCnpj());
        if (doc != null && clientes.existsByTenantIdAndCpfCnpjAndIdNot(me.tenantId(), doc, id)) {
            throw ApiException.conflict("documento_duplicado", "Ja existe cliente com este CPF/CNPJ");
        }
        c.atualizar(req.nome().trim(), doc, req.telefone(), req.email(), req.endereco());
        clientes.save(c);
        audit.recordCurrent("CLIENTE_ATUALIZADO", "cliente", id, null);
        return toResponse(c, me);
    }

    @Transactional
    public void excluir(UUID id) {
        Cliente c = carregar(id, CurrentUser.tenantId());
        c.excluir(clock.instant());
        clientes.save(c);
        audit.recordCurrent("CLIENTE_EXCLUIDO", "cliente", id, null);
    }

    private Cliente carregar(UUID id, UUID tenantId) {
        return clientes.findByIdAndTenantId(id, tenantId).orElseThrow(() -> ApiException.notFound("Cliente nao encontrado"));
    }

    /** Minimizacao (LGPD): quem so le clientes ve o documento mascarado. */
    private ClienteResponse toResponse(Cliente c, AuthenticatedPrincipal me) {
        String doc = c.getCpfCnpj();
        if (doc != null && !me.has("cliente:editar")) {
            doc = "*".repeat(Math.max(0, doc.length() - 2)) + doc.substring(Math.max(0, doc.length() - 2));
        }
        return new ClienteResponse(c.getId(), c.getNome(), doc, c.getTelefone(), c.getEmail(), c.getEndereco(),
                c.getCreatedAt(), c.getUpdatedAt());
    }
}
