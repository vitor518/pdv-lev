package app.plataforma.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import app.plataforma.support.AbstractIT;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.File;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Contrato: packages/api/openapi.yaml (fonte unica, usada para gerar os tipos do frontend) deve declarar
 * exatamente os mesmos metodos+caminhos que o backend expoe. Divergencia quebra o build.
 */
class OpenApiContractIT extends AbstractIT {
    private static final Set<String> METHODS = Set.of("get", "post", "put", "patch", "delete");

    @Test
    void especificacaoVersionadaCorrespondeAoBackend() throws Exception {
        String served = mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        Set<String> actual = operations(new ObjectMapper().readTree(served));
        File file = new File("../../packages/api/openapi.yaml");
        Set<String> declared = operations(new ObjectMapper(new YAMLFactory()).readTree(file));
        assertThat(actual).as("operacoes do backend x packages/api/openapi.yaml").isEqualTo(declared);
    }

    private static Set<String> operations(JsonNode doc) {
        Set<String> ops = new TreeSet<>();
        Iterator<Map.Entry<String, JsonNode>> paths = doc.get("paths").fields();
        while (paths.hasNext()) {
            var p = paths.next();
            p.getValue().fieldNames().forEachRemaining(m -> {
                if (METHODS.contains(m)) ops.add(m.toUpperCase() + " " + p.getKey());
            });
        }
        return ops;
    }
}
