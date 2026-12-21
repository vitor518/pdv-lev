package app.plataforma.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Atalhos para montar cenarios de catalogo e vendas via API. */
public abstract class AbstractApiIT extends AbstractIT {

    protected ResultActions postJson(String path, String token, Object body) throws Exception {
        var req = post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) req.header("Authorization", bearer(token));
        return mvc.perform(req);
    }

    protected UUID criarCategoria(String token, String nome) throws Exception {
        String body = postJson("/api/v1/categorias", token, Map.of("nome", nome)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(json.readTree(body).get("id").asText());
    }

    protected UUID criarProduto(String token, UUID categoriaId, String nome, String preco, int estoque) throws Exception {
        String body = postJson("/api/v1/produtos", token, Map.of("nome", nome, "preco", new java.math.BigDecimal(preco),
                "quantidadeEstoque", estoque, "categoriaId", categoriaId.toString()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return UUID.fromString(json.readTree(body).get("id").asText());
    }

    protected Map<String, Object> venda(UUID produtoId, int qtd) {
        return Map.of("itens", List.of(Map.of("produtoId", produtoId.toString(), "qtd", qtd)));
    }

    protected JsonNode readJson(String s) throws Exception {
        return json.readTree(s);
    }
}
