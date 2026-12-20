package app.plataforma.iam;

import app.plataforma.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/** Politica minima de senha (OWASP ASVS V2.1): comprimento 10..72 bytes (limite do BCrypt), sem senhas triviais. */
public final class PasswordPolicy {
    private static final Set<String> COMUNS = Set.of(
            "1234567890", "12345678910", "0123456789", "senha12345", "password12", "password123", "qwertyuiop",
            "1q2w3e4r5t", "abcdefghij", "senhasenha", "admin12345", "mudar12345");

    private PasswordPolicy() {}

    public static void validate(String senha, String email) {
        if (senha == null || senha.length() < 10) {
            throw ApiException.unprocessable("senha_fraca", "A senha deve ter ao menos 10 caracteres");
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.unprocessable("senha_fraca", "A senha deve ter no maximo 72 bytes");
        }
        if (senha.chars().distinct().count() < 4
                || COMUNS.contains(senha.toLowerCase())
                || (email != null && senha.equalsIgnoreCase(email))) {
            throw ApiException.unprocessable("senha_fraca", "Senha muito previsivel. Escolha outra");
        }
    }
}
