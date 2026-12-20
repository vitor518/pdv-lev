package app.plataforma.iam;

import static app.plataforma.iam.Permissao.*;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Papeis padrao criados para cada tenant (configuraveis depois). Corresponde a docs/MATRIZ_DE_PERMISSOES.md.
 * Celulas "com limite/aprovacao" da matriz NAO sao concedidas na Fase 0 (aprovacao de supervisor: Fase 1).
 */
public final class DefaultRoles {
    public static final String PROPRIETARIO = "Proprietário";
    public static final String ADMINISTRADOR = "Administrador";
    public static final String GERENTE = "Gerente";
    public static final String SUPERVISOR = "Supervisor";
    public static final String CAIXA = "Caixa";
    public static final String GARCOM = "Garçom";
    public static final String COZINHEIRO = "Cozinheiro";
    public static final String ESTOQUISTA = "Estoquista";
    public static final String FINANCEIRO = "Financeiro";
    public static final String CONTADOR = "Contador";
    public static final String ENTREGADOR = "Entregador";

    private DefaultRoles() {}

    public static Map<String, Set<Permissao>> all() {
        Map<String, Set<Permissao>> m = new LinkedHashMap<>();
        Set<Permissao> tudo = EnumSet.allOf(Permissao.class);
        m.put(PROPRIETARIO, tudo);
        m.put(ADMINISTRADOR, tudo);

        Set<Permissao> gerente = EnumSet.copyOf(tudo);
        gerente.removeAll(EnumSet.of(TENANT_CONFIGURAR, USUARIO_GERIR, PAPEL_GERIR, FISCAL_CANCELAR_INUTILIZAR,
                CLIENTE_EXPORTAR_EXCLUIR, AUDITORIA_LER, FINANCEIRO_EDITAR, RELATORIO_FINANCEIRO_DRE));
        m.put(GERENTE, gerente);

        m.put(SUPERVISOR, EnumSet.of(CATALOGO_LER, CATALOGO_DISPONIBILIDADE, ESTOQUE_LER, CAIXA_ABRIR_FECHAR,
                CAIXA_SANGRIA_SUPRIMENTO, CAIXA_CONFERIR_OUTROS, PEDIDO_CRIAR, PEDIDO_VER_TODOS,
                PEDIDO_ATUALIZAR_PREPARO, PEDIDO_CANCELAR_ITEM_ANTES_ENVIO, PEDIDO_CANCELAR_APOS_ENVIO, MESA_GERIR,
                PAGAMENTO_RECEBER, FISCAL_EMITIR, CLIENTE_LER, FIDELIDADE_RESGATAR, DELIVERY_DESPACHAR,
                RELATORIO_OPERACIONAL));
        m.put(CAIXA, EnumSet.of(CATALOGO_LER, CAIXA_ABRIR_FECHAR, PEDIDO_CRIAR, PEDIDO_VER_TODOS,
                PEDIDO_CANCELAR_ITEM_ANTES_ENVIO, MESA_GERIR, PAGAMENTO_RECEBER, FISCAL_EMITIR, CLIENTE_LER,
                CLIENTE_EDITAR, FIDELIDADE_RESGATAR, DELIVERY_DESPACHAR));
        m.put(GARCOM, EnumSet.of(CATALOGO_LER, PEDIDO_CRIAR, PEDIDO_CANCELAR_ITEM_ANTES_ENVIO, MESA_GERIR));
        m.put(COZINHEIRO, EnumSet.of(CATALOGO_LER, CATALOGO_DISPONIBILIDADE, PEDIDO_ATUALIZAR_PREPARO));
        m.put(ESTOQUISTA, EnumSet.of(CATALOGO_LER, ESTOQUE_LER, ESTOQUE_MOVIMENTAR, ESTOQUE_INVENTARIO, COMPRA_GERIR));
        m.put(FINANCEIRO, EnumSet.of(CATALOGO_LER, ESTOQUE_LER, COMPRA_GERIR, CAIXA_CONFERIR_OUTROS, FISCAL_LER_XML,
                CLIENTE_LER, FINANCEIRO_LER, FINANCEIRO_EDITAR, RELATORIO_OPERACIONAL, RELATORIO_FINANCEIRO_DRE,
                RELATORIO_EXPORTAR));
        m.put(CONTADOR, EnumSet.of(CATALOGO_LER, ESTOQUE_LER, FISCAL_LER_XML, FINANCEIRO_LER, RELATORIO_OPERACIONAL,
                RELATORIO_FINANCEIRO_DRE, RELATORIO_EXPORTAR));
        m.put(ENTREGADOR, EnumSet.of(DELIVERY_DESPACHAR));
        return m;
    }

    public static Set<String> codes(Set<Permissao> perms) {
        return perms.stream().map(Permissao::code).collect(Collectors.toSet());
    }

    public static Set<String> allCodes() {
        return Arrays.stream(Permissao.values()).map(Permissao::code).collect(Collectors.toSet());
    }
}
