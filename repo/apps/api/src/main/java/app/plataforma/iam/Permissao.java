package app.plataforma.iam;

/** Catalogo de permissoes (codigos estaveis usados em @PreAuthorize e no JWT). Ver docs/MATRIZ_DE_PERMISSOES.md. */
public enum Permissao {
    TENANT_CONFIGURAR("tenant:configurar"),
    USUARIO_GERIR("usuario:gerir"),
    PAPEL_GERIR("papel:gerir"),
    CATALOGO_LER("catalogo:ler"),
    CATALOGO_EDITAR("catalogo:editar"),
    CATALOGO_DISPONIBILIDADE("catalogo:disponibilidade"),
    AR_GERIR("ar:gerir"),
    ESTOQUE_LER("estoque:ler"),
    ESTOQUE_MOVIMENTAR("estoque:movimentar"),
    ESTOQUE_INVENTARIO("estoque:inventario"),
    FICHA_TECNICA_EDITAR("ficha_tecnica:editar"),
    COMPRA_GERIR("compra:gerir"),
    CAIXA_ABRIR_FECHAR("caixa:abrir_fechar"),
    CAIXA_SANGRIA_SUPRIMENTO("caixa:sangria_suprimento"),
    CAIXA_CONFERIR_OUTROS("caixa:conferir_outros"),
    PEDIDO_CRIAR("pedido:criar"),
    PEDIDO_VER_TODOS("pedido:ver_todos"),
    PEDIDO_ATUALIZAR_PREPARO("pedido:atualizar_preparo"),
    PEDIDO_CANCELAR_ITEM_ANTES_ENVIO("pedido:cancelar_item_antes_envio"),
    PEDIDO_CANCELAR_APOS_ENVIO("pedido:cancelar_apos_envio"),
    VENDA_CANCELAR_FINALIZADA("venda:cancelar_finalizada"),
    VENDA_ESTORNAR("venda:estornar"),
    DESCONTO_APLICAR("desconto:aplicar"),
    TAXA_SERVICO_ALTERAR("taxa_servico:alterar"),
    MESA_GERIR("mesa:gerir"),
    PAGAMENTO_RECEBER("pagamento:receber"),
    PAGAMENTO_ESTORNAR("pagamento:estornar"),
    FISCAL_EMITIR("fiscal:emitir"),
    FISCAL_CANCELAR_INUTILIZAR("fiscal:cancelar_inutilizar"),
    FISCAL_LER_XML("fiscal:ler_xml"),
    CLIENTE_LER("cliente:ler"),
    CLIENTE_EDITAR("cliente:editar"),
    CLIENTE_EXPORTAR_EXCLUIR("cliente:exportar_excluir"),
    FIDELIDADE_GERIR("fidelidade:gerir"),
    CUPOM_GERIR("cupom:gerir"),
    FIDELIDADE_RESGATAR("fidelidade:resgatar"),
    DELIVERY_DESPACHAR("delivery:despachar"),
    FINANCEIRO_LER("financeiro:ler"),
    FINANCEIRO_EDITAR("financeiro:editar"),
    RELATORIO_OPERACIONAL("relatorio:operacional"),
    RELATORIO_FINANCEIRO_DRE("relatorio:financeiro_dre"),
    RELATORIO_EXPORTAR("relatorio:exportar"),
    AUDITORIA_LER("auditoria:ler"),
    DISPOSITIVO_GERIR("dispositivo:gerir");

    private final String code;

    Permissao(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
