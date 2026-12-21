# Matriz de Permissões (proposta inicial)

Legenda: ● permitido · ◐ permitido com limite/aprovação · — negado. Papéis são **configuráveis por tenant**; esta é a configuração padrão. O escopo é sempre limitado ao tenant e às unidades atribuídas ao usuário. Papel "Sistema" (suporte da plataforma) é separado, auditado e sem acesso a dados de pagamento.

| Permissão (código) | Prop. | Adm. | Ger. | Superv. | Caixa | Garçom | Cozinha | Estoq. | Financ. | Cont. | Entreg. |
|---|---|---|---|---|---|---|---|---|---|---|---|
| `tenant:configurar` (marca, empresa, fiscal) | ● | ● | — | — | — | — | — | — | — | — | — |
| `usuario:gerir` | ● | ● | ◐ (abaixo do próprio nível) | — | — | — | — | — | — | — | — |
| `papel:gerir` | ● | ● | — | — | — | — | — | — | — | — | — |
| `catalogo:ler` | ● | ● | ● | ● | ● | ● | ● | ● | ● | ● | — |
| `catalogo:editar` (produto, preço, cardápio) | ● | ● | ● | — | — | — | — | — | — | — | — |
| `catalogo:disponibilidade` (esgotar item) | ● | ● | ● | ● | — | — | ● | — | — | — | — |
| `ar:gerir` (modelos 3D) | ● | ● | ● | — | — | — | — | — | — | — | — |
| `estoque:ler` | ● | ● | ● | ● | — | — | ◐ (consulta) | ● | ● | ● | — |
| `estoque:movimentar` (entrada/ajuste/perda) | ● | ● | ● | — | — | — | — | ● | — | — | — |
| `estoque:inventario` | ● | ● | ● | — | — | — | — | ● | — | — | — |
| `ficha_tecnica:editar` | ● | ● | ● | — | — | — | — | ◐ | — | — | — |
| `compra:gerir` | ● | ● | ● | — | — | — | — | ● | ● | — | — |
| `caixa:abrir_fechar` | ● | ● | ● | ● | ● | — | — | — | — | — | — |
| `caixa:sangria_suprimento` | ● | ● | ● | ● | ◐ (acima de limite exige aprovação) | — | — | — | — | — | — |
| `caixa:conferir_outros` | ● | ● | ● | ● | — | — | — | — | ● | — | — |
| `pedido:criar` | ● | ● | ● | ● | ● | ● | — | — | — | — | — |
| `pedido:ver_todos` | ● | ● | ● | ● | ● | ◐ (próprios/mesas) | ◐ (do setor) | — | ◐ | ◐ | ◐ (entregas) |
| `pedido:atualizar_preparo` (KDS) | ● | ● | ● | ● | — | — | ● | — | — | — | — |
| `pedido:cancelar_item_antes_envio` | ● | ● | ● | ● | ● | ● | — | — | — | — | — |
| `pedido:cancelar_apos_envio` | ● | ● | ● | ● | ◐ (aprovação) | ◐ (aprovação) | — | — | — | — | — |
| `venda:cancelar_finalizada` / `venda:estornar` | ● | ● | ● | ◐ (limite) | — | — | — | — | — | — | — |
| `desconto:aplicar` | ● | ● | ● (até X%) | ◐ (até Y%) | ◐ (até Z%, acima exige aprovação) | — | — | — | — | — | — |
| `taxa_servico:alterar` | ● | ● | ● | — | — | — | — | — | — | — | — |
| `mesa:gerir` (abrir, transferir, agrupar, dividir) | ● | ● | ● | ● | ● | ● | — | — | — | — | — |
| `pagamento:receber` | ● | ● | ● | ● | ● | ◐ (se habilitado) | — | — | — | — | — |
| `pagamento:estornar` | ● | ● | ● | ◐ | — | — | — | — | ◐ | — | — |
| `fiscal:emitir` | ● | ● | ● | ● | ● | — | — | — | — | — | — |
| `fiscal:cancelar_inutilizar` | ● | ● | ● | — | — | — | — | — | — | ◐ | — |
| `fiscal:ler_xml` | ● | ● | ● | — | — | — | — | — | ● | ● | — |
| `cliente:ler` | ● | ● | ● | ● | ● | ◐ | — | — | ● | — | ◐ (entrega) |
| `cliente:editar` | ● | ● | ● | — | ● | — | — | — | — | — | — |
| `cliente:exportar_excluir` (LGPD) | ● | ● | — | — | — | — | — | — | — | — | — |
| `fidelidade:gerir`, `cupom:gerir` | ● | ● | ● | — | — | — | — | — | — | — | — |
| `fidelidade:resgatar` | ● | ● | ● | ● | ● | — | — | — | — | — | — |
| `delivery:despachar` | ● | ● | ● | ● | ● | — | — | — | — | — | ● (aceitar/atualizar própria) |
| `financeiro:ler` / `financeiro:editar` | ● | ● | ◐ (leitura) | — | — | — | — | — | ● | ● (leitura) | — |
| `relatorio:operacional` | ● | ● | ● | ● | — | — | — | ◐ (estoque) | ● | ● | — |
| `relatorio:financeiro_dre` | ● | ● | ◐ | — | — | — | — | — | ● | ● | — |
| `relatorio:exportar` | ● | ● | ● | — | — | — | — | — | ● | ● | — |
| `auditoria:ler` | ● | ● | — | — | — | — | — | — | — | — | — |
| `dispositivo:gerir` | ● | ● | ● | — | — | — | — | — | — | — | — |

## Regras transversais

1. **Aprovação de supervisor:** ações marcadas ◐ por aprovação exigem PIN/token de quem tem a permissão plena; o evento registra solicitante, aprovador, motivo e valor.
2. **Limites configuráveis** (desconto %, sangria R$, estorno R$) ficam em `papel_permissao.limite`.
3. **Menor privilégio:** entregador e cozinha enxergam só o necessário (nome/endereço do cliente apenas durante a entrega ativa).
4. **Contador** tem acesso somente leitura a fiscal/financeiro/relatórios e é limitado ao período contratado.
5. **Toda negação e toda ação sensível** vão para `auditoria_evento`.
6. **Testes automatizados** cobrem cada linha da matriz (permitido, negado, fora do tenant, fora da unidade).
7. Dispositivos (totem/KDS) usam **papéis de máquina** próprios, sem permissões de gestão.
