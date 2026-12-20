package app.plataforma.venda;

import static app.plataforma.venda.VendaService.*;

import app.plataforma.common.PageRequests;
import app.plataforma.common.PageResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/vendas")
public class VendaController {
    private static final Map<String, String> SORTS = Map.of("data", "data", "total", "total");

    private final VendaService service;

    public VendaController(VendaService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('pedido:criar')")
    public ResponseEntity<VendaResponse> criar(@Valid @RequestBody VendaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(req));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('pedido:ver_todos')")
    public PageResponse<VendaResumo> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "data,desc") String sort) {
        return service.listar(dataInicio, dataFim, PageRequests.of(page, size, sort, SORTS, "data"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('pedido:ver_todos')")
    public VendaResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasAuthority('venda:cancelar_finalizada')")
    public VendaResponse cancelar(@PathVariable UUID id, @Valid @RequestBody CancelamentoRequest req) {
        return service.cancelar(id, req.motivo());
    }
}
