package app.plataforma.catalogo;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

final class ProdutoSpecs {
    private ProdutoSpecs() {}

    static Specification<Produto> tenant(UUID tenantId) {
        return (root, q, cb) -> cb.equal(root.get("tenantId"), tenantId);
    }

    static Specification<Produto> nomeContem(String termo) {
        String like = "%" + termo.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, q, cb) -> cb.like(cb.lower(root.get("nome")), like, '\\');
    }

    static Specification<Produto> categoria(UUID id) {
        return (root, q, cb) -> cb.equal(root.get("categoria").get("id"), id);
    }

    static Specification<Produto> status(StatusProduto status) {
        return (root, q, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Produto> estoqueMenorQue(int limite) {
        return (root, q, cb) -> cb.lessThan(root.<Integer>get("quantidadeEstoque"), limite);
    }

    static Specification<Produto> precoMin(BigDecimal min) {
        return (root, q, cb) -> cb.greaterThanOrEqualTo(root.get("preco"), min);
    }

    static Specification<Produto> precoMax(BigDecimal max) {
        return (root, q, cb) -> cb.lessThanOrEqualTo(root.get("preco"), max);
    }
}
