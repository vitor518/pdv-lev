package app.plataforma.iam;

import java.util.List;
import java.util.UUID;

/** Dados do usuario devolvidos ao cliente. Nunca inclui hash de senha. */
public record UsuarioResumo(UUID id, String nome, String email, String empresa, List<String> papeis,
                            List<String> permissoes) {}
