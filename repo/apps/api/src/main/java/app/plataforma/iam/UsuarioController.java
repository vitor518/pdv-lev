package app.plataforma.iam;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UsuarioController {
    public record PerfilRequest(@NotBlank @Size(max = 150) String nome) {}

    public record TrocaSenhaRequest(@NotBlank @Size(max = 128) String senhaAtual,
                                    @NotBlank @Size(max = 128) String novaSenha) {}

    public record CriarUsuarioRequest(@NotBlank @Size(max = 150) String nome,
                                      @NotBlank @Email @Size(max = 254) String email,
                                      @NotBlank @Size(max = 128) String senha,
                                      @NotNull UUID papelId) {}

    public record AtualizarUsuarioRequest(Boolean ativo, UUID papelId) {}

    public record PapelResponse(UUID id, String nome, List<String> permissoes) {}

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/usuario/perfil")
    public UsuarioResumo perfil() {
        return service.perfil();
    }

    @PutMapping("/api/v1/usuario/perfil")
    public UsuarioResumo atualizarPerfil(@Valid @RequestBody PerfilRequest req) {
        return service.atualizarPerfil(req.nome());
    }

    @PostMapping("/api/v1/usuario/senha")
    public ResponseEntity<Void> trocarSenha(@Valid @RequestBody TrocaSenhaRequest req) {
        service.trocarSenha(req.senhaAtual(), req.novaSenha());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/usuarios")
    @PreAuthorize("hasAuthority('usuario:gerir')")
    public List<UsuarioResumo> listar() {
        return service.listar();
    }

    @PostMapping("/api/v1/usuarios")
    @PreAuthorize("hasAuthority('usuario:gerir')")
    public ResponseEntity<UsuarioResumo> criar(@Valid @RequestBody CriarUsuarioRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.criar(req.nome(), req.email(), req.senha(), req.papelId()));
    }

    @PatchMapping("/api/v1/usuarios/{id}")
    @PreAuthorize("hasAuthority('usuario:gerir')")
    public UsuarioResumo atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarUsuarioRequest req) {
        return service.atualizar(id, req.ativo(), req.papelId());
    }

    @GetMapping("/api/v1/papeis")
    @PreAuthorize("hasAuthority('usuario:gerir')")
    public List<PapelResponse> papeis() {
        return service.listarPapeis().stream()
                .map(p -> new PapelResponse(p.getId(), p.getNome(), p.getPermissoes().stream().sorted().toList()))
                .toList();
    }
}
