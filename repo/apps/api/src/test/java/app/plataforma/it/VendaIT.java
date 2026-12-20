package app.plataforma.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.plataforma.support.AbstractApiIT;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class VendaIT extends AbstractApiIT {

    private int estoque(String token, UUID prod) throws Exception {
        String b = mvc.perform(get("/api/v1/produtos/" + prod).header("Authorization", bearer(token)))
                .andReturn().getResponse().getContentAsString();
        return readJson(b).get("quantidadeEstoque").asInt();
    }

    @Test
    void quantidadeInvalidaNaoGeraEntradaDeEstoque() throws Exception {
        String dono = token(fixtures.novoTenant("Venda 1").ownerEmail());
        UUID prod = criarProduto(dono, criarCategoria(dono, "Lanches"), "Burger", "10.00", 10);
        // o legado aceitava quantidade negativa: aumentava o estoque e gerava total negativo
        postJson("/api/v1/vendas", dono, venda(prod, -5)).andExpect(status().isBadRequest());
        postJson("/api/v1/vendas", dono, venda(prod, 0)).andExpect(status().isBadRequest());
        postJson("/api/v1/vendas", dono, Map.of("itens", List.of())).andExpect(status().isBadRequest());
        postJson("/api/v1/vendas", dono, Map.of()).andExpect(status().isBadRequest());
        assertThat(estoque(dono, prod)).isEqualTo(10);
    }

    @Test
    void precoVemSempreDoServidorEEstoqueInsuficienteNaoAlteraNada() throws Exception {
        String dono = token(fixtures.novoTenant("Venda 2").ownerEmail());
        UUID prod = criarProduto(dono, criarCategoria(dono, "Lanches"), "Burger", "12.50", 3);
        // cliente tenta impor preco: campo e ignorado
        postJson("/api/v1/vendas", dono, Map.of("itens", List.of(Map.of("produtoId", prod.toString(), "qtd", 2, "precoUnitario", 0.01))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(25.0));
        postJson("/api/v1/vendas", dono, venda(prod, 2)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("estoque_insuficiente"));
        assertThat(estoque(dono, prod)).isEqualTo(1);
    }

    @Test
    void vendaMultiItemEhAtomica() throws Exception {
        String dono = token(fixtures.novoTenant("Venda 3").ownerEmail());
        UUID cat = criarCategoria(dono, "Lanches");
        UUID p1 = criarProduto(dono, cat, "Burger", "10.00", 5);
        UUID p2 = criarProduto(dono, cat, "Suco", "5.00", 1);
        // segundo item sem estoque: o primeiro NAO pode ficar baixado
        postJson("/api/v1/vendas", dono, Map.of("itens", List.of(
                Map.of("produtoId", p1.toString(), "qtd", 2), Map.of("produtoId", p2.toString(), "qtd", 2))))
                .andExpect(status().isConflict());
        assertThat(estoque(dono, p1)).isEqualTo(5);
        assertThat(estoque(dono, p2)).isEqualTo(1);
    }

    @Test
    void mesmaOperationIdNaoDuplicaAVenda() throws Exception {
        String dono = token(fixtures.novoTenant("Venda 4").ownerEmail());
        UUID prod = criarProduto(dono, criarCategoria(dono, "Lanches"), "Burger", "10.00", 10);
        String op = UUID.randomUUID().toString();
        Map<String, Object> body = Map.of("operationId", op, "itens", List.of(Map.of("produtoId", prod.toString(), "qtd", 3)));
        String r1 = postJson("/api/v1/vendas", dono, body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String r2 = postJson("/api/v1/vendas", dono, body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertThat(readJson(r2).get("id").asText()).isEqualTo(readJson(r1).get("id").asText());
        assertThat(estoque(dono, prod)).isEqualTo(7);
    }

    @Test
    void concorrenciaNuncaVendeMaisDoQueOEstoque() throws Exception {
        String dono = token(fixtures.novoTenant("Venda 5").ownerEmail());
        UUID prod = criarProduto(dono, criarCategoria(dono, "Lanches"), "Burger", "10.00", 10);
        int threads = 25;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            Callable<Integer> c = () -> {
                go.await();
                return postJson("/api/v1/vendas", dono, venda(prod, 1)).andReturn().getResponse().getStatus();
            };
            results.add(pool.submit(c));
        }
        go.countDown();
        int ok = 0, conflito = 0;
        for (Future<Integer> f : results) {
            int s = f.get();
            if (s == 201) ok++;
            else if (s == 409) conflito++;
        }
        pool.shutdown();
        assertThat(ok).isEqualTo(10);
        assertThat(conflito).isEqualTo(15);
        assertThat(estoque(dono, prod)).isZero();
    }

    @Test
    void cancelarDevolveEstoqueUmaUnicaVezEExigePermissao() throws Exception {
        var t = fixtures.novoTenant("Venda 6");
        String dono = token(t.ownerEmail());
        String caixa = token(fixtures.novoUsuario(t.tenantId(), app.plataforma.iam.DefaultRoles.CAIXA));
        UUID prod = criarProduto(dono, criarCategoria(dono, "Lanches"), "Burger", "10.00", 10);
        String v = postJson("/api/v1/vendas", caixa, venda(prod, 4)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = readJson(v).get("id").asText();
        assertThat(estoque(dono, prod)).isEqualTo(6);

        postJson("/api/v1/vendas/" + id + "/cancelar", caixa, Map.of("motivo", "erro")).andExpect(status().isForbidden());
        postJson("/api/v1/vendas/" + id + "/cancelar", dono, Map.of()).andExpect(status().isBadRequest());
        postJson("/api/v1/vendas/" + id + "/cancelar", dono, Map.of("motivo", "cliente desistiu"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADA"));
        assertThat(estoque(dono, prod)).isEqualTo(10);
        postJson("/api/v1/vendas/" + id + "/cancelar", dono, Map.of("motivo", "de novo")).andExpect(status().isConflict());
        assertThat(estoque(dono, prod)).isEqualTo(10);
    }

    @Test
    void produtoInativoOuExcluidoNaoVende() throws Exception {
        String dono = token(fixtures.novoTenant("Venda 7").ownerEmail());
        UUID cat = criarCategoria(dono, "Lanches");
        UUID prod = criarProduto(dono, cat, "Burger", "10.00", 10);
        postJson("/api/v1/produtos/" + prod + "/estoque/ajuste", dono, Map.of("delta", -20, "motivo", "x")).andExpect(status().isConflict());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/produtos/" + prod)
                .header("Authorization", bearer(dono))).andExpect(status().isNoContent());
        postJson("/api/v1/vendas", dono, venda(prod, 1)).andExpect(status().isUnprocessableEntity());
    }
}
