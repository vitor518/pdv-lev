package app.plataforma.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.plataforma.support.AbstractApiIT;
import app.plataforma.support.Fixtures;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class AuthIT extends AbstractApiIT {

    @Test
    void loginDevolveTokenCookieHttpOnlyEnuncaOHashDaSenha() throws Exception {
        var t = fixtures.novoTenant("Loja Auth 1");
        MvcResult r = loginResult(t.ownerEmail(), Fixtures.PASSWORD);
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        String body = r.getResponse().getContentAsString();
        assertThat(readJson(body).get("accessToken").asText()).isNotBlank();
        assertThat(body).doesNotContainIgnoringCase("senhaHash").doesNotContain("$2a$").doesNotContain("\"senha\"");
        String setCookie = r.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("refresh_token=").contains("HttpOnly").contains("Path=/api/v1/auth");
    }

    @Test
    void credenciaisInvalidasDevolve401ComMesmaMensagemParaUsuarioInexistente() throws Exception {
        var t = fixtures.novoTenant("Loja Auth 2");
        MvcResult errada = loginResult(t.ownerEmail(), "senha-errada-123");
        MvcResult inexistente = loginResult("nao-existe@teste.com", "senha-errada-123");
        assertThat(errada.getResponse().getStatus()).isEqualTo(401);
        assertThat(inexistente.getResponse().getStatus()).isEqualTo(401);
        assertThat(readJson(errada.getResponse().getContentAsString()).get("code").asText()).isEqualTo("credenciais_invalidas");
        assertThat(readJson(inexistente.getResponse().getContentAsString()).get("detail").asText())
                .isEqualTo(readJson(errada.getResponse().getContentAsString()).get("detail").asText());
    }

    @Test
    void bloqueiaContaAposCincoFalhasMesmoComSenhaCorreta() throws Exception {
        var t = fixtures.novoTenant("Loja Auth 3");
        for (int i = 0; i < 5; i++) {
            assertThat(loginResult(t.ownerEmail(), "senha-errada-123").getResponse().getStatus()).isEqualTo(401);
        }
        assertThat(loginResult(t.ownerEmail(), Fixtures.PASSWORD).getResponse().getStatus()).isEqualTo(401);
        clock().advance(Duration.ofMinutes(16));
        assertThat(loginResult(t.ownerEmail(), Fixtures.PASSWORD).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void corpoInvalidoDevolve400NaoErro500() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validacao"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{nao-e-json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cadastroPublicoNaoExiste() throws Exception {
        postJson("/api/v1/auth/register", null, Map.of("nome", "x", "email", "x@x.com", "senha", "Senha-Forte-123", "role", "ADMIN"))
                .andExpect(status().isUnauthorized());
        postJson("/api/auth/register", null, Map.of("nome", "x", "email", "x@x.com", "senha", "Senha-Forte-123", "role", "ADMIN"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotacionaEReusoRevogaAFamilia() throws Exception {
        var t = fixtures.novoTenant("Loja Auth 4");
        MvcResult login = loginResult(t.ownerEmail(), Fixtures.PASSWORD);
        String c1 = cookieValue(login);

        MvcResult r1 = mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", c1)))
                .andExpect(status().isOk()).andReturn();
        String c2 = cookieValue(r1);
        assertThat(c2).isNotEqualTo(c1);

        // reuso imediato do token antigo: tratado como corrida do cliente (nao derruba a sessao)
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", c1))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", c2))).andExpect(status().isOk());

        // reuso depois da janela de tolerancia: roubo presumido, familia inteira revogada
        clock().advance(Duration.ofSeconds(30));
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", c1))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", c2))).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshComOrigemNaoPermitidaEhRecusado() throws Exception {
        var t = fixtures.novoTenant("Loja Auth 5");
        String c = cookieValue(loginResult(t.ownerEmail(), Fixtures.PASSWORD));
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", c)).header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutRevogaARenovacao() throws Exception {
        var t = fixtures.novoTenant("Loja Auth 6");
        String c = cookieValue(loginResult(t.ownerEmail(), Fixtures.PASSWORD));
        mvc.perform(post("/api/v1/auth/logout").cookie(new Cookie("refresh_token", c))).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", c))).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenAdulteradoOuExpiradoEhRejeitado() throws Exception {
        var t = fixtures.novoTenant("Loja Auth 7");
        String token = token(t.ownerEmail());
        mvc.perform(get("/api/v1/produtos").header("Authorization", bearer(token))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/produtos").header("Authorization", bearer(token + "x"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/produtos")).andExpect(status().isUnauthorized());
        clock().advance(Duration.ofMinutes(11));
        mvc.perform(get("/api/v1/produtos").header("Authorization", bearer(token))).andExpect(status().isUnauthorized());
    }

    @Test
    void trocaDeSenhaEncerraSessoes() throws Exception {
        var t = fixtures.novoTenant("Loja Auth 8");
        MvcResult login = loginResult(t.ownerEmail(), Fixtures.PASSWORD);
        String access = readJson(login.getResponse().getContentAsString()).get("accessToken").asText();
        String c = cookieValue(login);
        postJson("/api/v1/usuario/senha", access, Map.of("senhaAtual", "errada-errada-1", "novaSenha", "Outra-Senha-456"))
                .andExpect(status().isUnprocessableEntity());
        postJson("/api/v1/usuario/senha", access, Map.of("senhaAtual", Fixtures.PASSWORD, "novaSenha", "123"))
                .andExpect(status().isUnprocessableEntity());
        postJson("/api/v1/usuario/senha", access, Map.of("senhaAtual", Fixtures.PASSWORD, "novaSenha", "Outra-Senha-456"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", c))).andExpect(status().isUnauthorized());
        assertThat(loginResult(t.ownerEmail(), "Outra-Senha-456").getResponse().getStatus()).isEqualTo(200);
    }

    private static String cookieValue(MvcResult r) {
        String h = r.getResponse().getHeader("Set-Cookie");
        return h.substring(h.indexOf('=') + 1, h.indexOf(';'));
    }
}
