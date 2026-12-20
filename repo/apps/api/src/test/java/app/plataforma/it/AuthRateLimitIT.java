package app.plataforma.it;

import static org.assertj.core.api.Assertions.assertThat;

import app.plataforma.support.AbstractApiIT;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.security.auth-rate-limit-per-minute=3")
class AuthRateLimitIT extends AbstractApiIT {

    @Test
    void limitaTentativasPorIp() throws Exception {
        int ultimo = 0;
        for (int i = 0; i < 6; i++) {
            ultimo = loginResult("alguem@teste.com", "qualquer-senha-123").getResponse().getStatus();
        }
        assertThat(ultimo).isEqualTo(429);
    }
}
