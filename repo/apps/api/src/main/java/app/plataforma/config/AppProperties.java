package app.plataforma.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Toda configuracao da aplicacao. Nenhum segredo tem valor padrao (ver application.yml e .env.example). */
@ConfigurationProperties(prefix = "app")
@Validated
public record AppProperties(
        @Valid @NotNull Product product,
        @NotBlank String timezone,
        @Valid @NotNull Swagger swagger,
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Refresh refresh,
        @Valid @NotNull Cors cors,
        @Valid @NotNull Security security,
        @Valid @NotNull Estoque estoque,
        @Valid @NotNull Bootstrap bootstrap) {

    public record Product(@NotBlank String name) {}

    public record Swagger(boolean enabled) {}

    public record Jwt(@NotBlank String secret, @NotBlank String issuer, @NotNull Duration accessTtl) {}

    public record Refresh(
            @NotNull Duration ttl,
            @NotBlank String cookieName,
            @NotBlank String cookiePath,
            boolean cookieSecure,
            @NotBlank String cookieSameSite) {}

    public record Cors(@NotBlank String allowedOrigins) {
        public List<String> origins() {
            List<String> list = Arrays.stream(allowedOrigins.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
            if (list.contains("*")) {
                throw new IllegalStateException("APP_CORS_ORIGINS nao pode conter '*' (cookies/credenciais habilitados)");
            }
            return list;
        }
    }

    public record Security(
            @Min(1) int loginMaxFailures, @NotNull Duration loginLockout, @Min(1) int authRateLimitPerMinute) {}

    public record Estoque(@Min(0) int limiteBaixo) {}

    public record Bootstrap(String adminEmail, String adminPassword, String tenantName) {
        public boolean enabled() {
            return adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank();
        }
    }
}
