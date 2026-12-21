package app.plataforma.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.plataforma.support.AbstractApiIT;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Uma empresa jamais enxerga ou altera dados de outra. Tudo deve parecer inexistente (404/422), nunca 403 com vazamento. */
class TenantIsolationIT extends AbstractApiIT {

    @Test
    void tenantBNaoAcessaDadosDoTenantA() throws Exception {
        String a = token(fixtures.novoTenant("Isolamento A").ownerEmail());
        String b = token(fixtures.novoTenant("Isolamento B").ownerEmail());

        UUID catA = criarCategoria(a, "Lanches");
        UUID prodA = criarProduto(a, catA, "Burger", "25.00", 50);
        String clienteA = postJson("/api/v1/clientes", a, Map.of("nome", "Cliente A", "cpfCnpj", "529.982.247-25"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        UUID clienteIdA = UUID.fromString(readJson(clienteA).get("id").asText());
        String vendaA = postJson("/api/v1/vendas", a, venda(prodA, 1)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID vendaIdA = UUID.fromString(readJson(vendaA).get("id").asText());

        // leitura
        mvc.perform(get("/api/v1/produtos/" + prodA).header("Authorization", bearer(b))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/clientes/" + clienteIdA).header("Authorization", bearer(b))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/vendas/" + vendaIdA).header("Authorization", bearer(b))).andExpect(status().isNotFound());

        // listagens do B nao contem nada do A
        String listaProdutosB = mvc.perform(get("/api/v1/produtos").header("Authorization", bearer(b)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(readJson(listaProdutosB).get("totalElements").asLong()).isZero();
        String listaClientesB = mvc.perform(get("/api/v1/clientes").header("Authorization", bearer(b)))
                .andReturn().getResponse().getContentAsString();
        assertThat(readJson(listaClientesB).get("totalElements").asLong()).isZero();
        String listaVendasB = mvc.perform(get("/api/v1/vendas").header("Authorization", bearer(b)))
                .andReturn().getResponse().getContentAsString();
        assertThat(readJson(listaVendasB).get("totalElements").asLong()).isZero();

        // escrita
        UUID catB = criarCategoria(b, "Bebidas");
        Map<String, Object> upd = Map.of("nome", "Hackeado", "preco", 1, "categoriaId", catB.toString(), "status", "ATIVO");
        mvc.perform(put("/api/v1/produtos/" + prodA).header("Authorization", bearer(b))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(upd))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/produtos/" + prodA).header("Authorization", bearer(b))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/clientes/" + clienteIdA).header("Authorization", bearer(b))).andExpect(status().isNotFound());
        postJson("/api/v1/vendas/" + vendaIdA + "/cancelar", b, Map.of("motivo", "tentativa")).andExpect(status().isNotFound());
        postJson("/api/v1/produtos/" + prodA + "/estoque/ajuste", b, Map.of("delta", 100, "motivo", "x")).andExpect(status().isNotFound());

        // referencias cruzadas
        postJson("/api/v1/vendas", b, venda(prodA, 1)).andExpect(status().isUnprocessableEntity());
        postJson("/api/v1/vendas", b, Map.of("clienteId", clienteIdA.toString(),
                "itens", java.util.List.of(Map.of("produtoId", criarProduto(b, catB, "Suco", "8.00", 10).toString(), "qtd", 1))))
                .andExpect(status().isUnprocessableEntity());
        postJson("/api/v1/produtos", b, Map.of("nome", "X", "preco", 1, "quantidadeEstoque", 1, "categoriaId", catA.toString()))
                .andExpect(status().isUnprocessableEntity());

        // o dado do A permanece intacto
        String produtoA = mvc.perform(get("/api/v1/produtos/" + prodA).header("Authorization", bearer(a)))
                .andReturn().getResponse().getContentAsString();
        assertThat(readJson(produtoA).get("nome").asText()).isEqualTo("Burger");
        assertThat(readJson(produtoA).get("quantidadeEstoque").asInt()).isEqualTo(49);
    }

    @Test
    void mesmoNomeDeCategoriaEMesmoCpfSaoPermitidosEmTenantsDiferentes() throws Exception {
        String a = token(fixtures.novoTenant("Isolamento C").ownerEmail());
        String b = token(fixtures.novoTenant("Isolamento D").ownerEmail());
        criarCategoria(a, "Pizzas");
        criarCategoria(b, "Pizzas");
        postJson("/api/v1/clientes", a, Map.of("nome", "Ana", "cpfCnpj", "52998224725")).andExpect(status().isCreated());
        postJson("/api/v1/clientes", b, Map.of("nome", "Ana", "cpfCnpj", "52998224725")).andExpect(status().isCreated());
        postJson("/api/v1/clientes", a, Map.of("nome", "Ana 2", "cpfCnpj", "529.982.247-25")).andExpect(status().isConflict());
    }
}
