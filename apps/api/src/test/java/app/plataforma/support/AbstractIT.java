package app.plataforma.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Base dos testes de integracao: PostgreSQL real (Testcontainers) + migrations Flyway reais. Requer Docker. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(AbstractIT.ClockConfig.class)
public abstract class AbstractIT {

    // Singleton: iniciado uma unica vez para toda a suite. Nao usar @Container/@Testcontainers aqui:
    // a extensao encerraria o contêiner ao fim de cada classe IT, mas o Spring cacheia o
    // ApplicationContext/DataSource apontando para a porta antiga, quebrando as classes seguintes.
    static final PostgreSQLContainer<?> PG = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        PG.start();
    }

    @DynamicPropertySource
    static void db(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PG::getJdbcUrl);
        r.add("spring.datasource.username", PG::getUsername);
        r.add("spring.datasource.password", PG::getPassword);
    }

    // Importada explicitamente acima: @TestConfiguration aninhada em classe abstrata
    // nao e detectada automaticamente nas subclasses, e o Clock de producao acabava injetado.
    @TestConfiguration
    public static class ClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock();
        }
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected Fixtures fixtures;
    @Autowired protected Clock clock;

    protected MutableClock clock() {
        return (MutableClock) clock;
    }

    @BeforeEach
    void resetClock() {
        clock().reset();
    }

    protected MvcResult loginResult(String email, String senha) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("email", email, "senha", senha)))).andReturn();
    }

    protected String token(String email) throws Exception {
        MvcResult r = loginResult(email, Fixtures.PASSWORD);
        JsonNode body = json.readTree(r.getResponse().getContentAsString());
        if (!body.hasNonNull("accessToken")) {
            throw new IllegalStateException("Login falhou para " + email + ": " + r.getResponse().getContentAsString());
        }
        return body.get("accessToken").asText();
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }
}
