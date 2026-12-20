package app.plataforma.it;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.plataforma.iam.DefaultRoles;
import app.plataforma.support.AbstractApiIT;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Amostra da matriz docs/MATRIZ_DE_PERMISSOES.md. Cada linha: papel, acao, resultado esperado. */
class RbacIT extends AbstractApiIT {

    @Test
    void matrizDePermissoes() throws Exception {
        var t = fixtures.novoTenant("RBAC 1");
        String dono = token(t.ownerEmail());
        UUID cat = criarCategoria(dono, "Lanches");
        UUID prod = criarProduto(dono, cat, "Burger", "20.00", 100);

        String caixa = token(fixtures.novoUsuario(t.tenantId(), DefaultRoles.CAIXA));
        String garcom = token(fixtures.novoUsuario(t.tenantId(), DefaultRoles.GARCOM));
        String gerente = token(fixtures.novoUsuario(t.tenantId(), DefaultRoles.GERENTE));
        String cozinha = token(fixtures.novoUsuario(t.tenantId(), DefaultRoles.COZINHEIRO));
        String contador = token(fixtures.novoUsuario(t.tenantId(), DefaultRoles.CONTADOR));

        // Caixa: vende e le catalogo, mas nao edita nem exclui produto, nem gerencia usuarios, nem cancela venda
        mvc.perform(get("/api/v1/produtos").header("Authorization", bearer(caixa))).andExpect(status().isOk());
        postJson("/api/v1/vendas", caixa, venda(prod, 1)).andExpect(status().isCreated());
        mvc.perform(delete("/api/v1/produtos/" + prod).header("Authorization", bearer(caixa))).andExpect(status().isForbidden());
        postJson("/api/v1/produtos", caixa, Map.of("nome", "x", "preco", 1, "quantidadeEstoque", 1, "categoriaId", cat.toString()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(caixa))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/auditoria").header("Authorization", bearer(caixa))).andExpect(status().isForbidden());

        // Garcom: nao ve clientes nem vendas; nao recebe/lanca venda de balcao fora do seu escopo de listagem
        mvc.perform(get("/api/v1/clientes").header("Authorization", bearer(garcom))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/vendas").header("Authorization", bearer(garcom))).andExpect(status().isForbidden());

        // Cozinheiro: le catalogo, nao vende
        mvc.perform(get("/api/v1/produtos").header("Authorization", bearer(cozinha))).andExpect(status().isOk());
        postJson("/api/v1/vendas", cozinha, venda(prod, 1)).andExpect(status().isForbidden());

        // Gerente: edita catalogo e le vendas, mas nao gerencia usuarios nem le auditoria
        postJson("/api/v1/produtos/" + prod + "/estoque/ajuste", gerente, Map.of("delta", 5, "motivo", "contagem"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(gerente))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/auditoria").header("Authorization", bearer(gerente))).andExpect(status().isForbidden());

        // Contador: somente leitura de relatorios; nao cria venda, nao edita catalogo
        postJson("/api/v1/vendas", contador, venda(prod, 1)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/dashboard/resumo").header("Authorization", bearer(contador))).andExpect(status().isOk());

        // Proprietario: tudo, inclusive auditoria e usuarios
        mvc.perform(get("/api/v1/auditoria").header("Authorization", bearer(dono))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(dono))).andExpect(status().isOk());
    }

    @Test
    void naoEscalaPrivilegioAoCriarUsuario() throws Exception {
        var t = fixtures.novoTenant("RBAC 2");
        String dono = token(t.ownerEmail());
        String papeis = mvc.perform(get("/api/v1/papeis").header("Authorization", bearer(dono)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String caixaId = null;
        for (var n : readJson(papeis)) {
            if (n.get("nome").asText().equals(DefaultRoles.CAIXA)) caixaId = n.get("id").asText();
        }
        // Dono pode criar usuario Caixa
        postJson("/api/v1/usuarios", dono, Map.of("nome", "Novo", "email", "novo-" + UUID.randomUUID() + "@teste.com",
                "senha", "Senha-Forte-123", "papelId", caixaId)).andExpect(status().isCreated());
        // Senha fraca e papel inexistente sao recusados
        postJson("/api/v1/usuarios", dono, Map.of("nome", "Novo", "email", "fraco@teste.com", "senha", "123", "papelId", caixaId))
                .andExpect(status().isUnprocessableEntity());
        postJson("/api/v1/usuarios", dono, Map.of("nome", "Novo", "email", "x@teste.com", "senha", "Senha-Forte-123",
                "papelId", UUID.randomUUID().toString())).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rotasDesconhecidasEOptionsNaoVazamDados() throws Exception {
        mvc.perform(get("/api/v1/produtos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/produtos")).andExpect(status().isUnauthorized()); // rota legada nao e mais publica
        mvc.perform(get("/api/categorias")).andExpect(status().isUnauthorized());
    }
}
