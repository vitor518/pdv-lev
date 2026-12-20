# Modelo Inicial de Dados

Convenções: PostgreSQL; PK `uuid` (v7); `tenant_id uuid not null` em toda tabela de negócio (omitido abaixo por brevidade, salvo nas tabelas-raiz); `created_at/updated_at timestamptz`, `created_by/updated_by uuid`; `version bigint` para controle otimista; `deleted_at` (soft delete) onde há histórico a preservar; dinheiro `numeric(14,2)`, quantidades `numeric(14,3)`. Unicidades são **por tenant** (`unique (tenant_id, ...)`). RLS habilitado em todas as tabelas com `tenant_id`.

## 1. Núcleo (tenant, IAM)

| Tabela | Campos principais |
|---|---|
| `tenant` | id, nome, slug_publico, status, plano, config_marca (jsonb: nome, logo, cores) |
| `empresa` | tenant_id, razao_social, cnpj, regime_tributario, endereco |
| `unidade` | empresa_id, nome, endereco, fuso, ativa, config_operacional (jsonb) |
| `dispositivo` | unidade_id, tipo (PDV, SMARTPOS, TOTEM, KDS, GARCOM), nome, chave_hash, ultimo_sync_em, ativo |
| `usuario` | email (unique por tenant), nome, senha_hash, pin_hash, ativo, mfa |
| `papel` | tenant_id, nome, sistema (bool) |
| `permissao` | codigo (ex.: `pedido:cancelar`), descricao |
| `papel_permissao` | papel_id, permissao_id, limite (jsonb, ex.: desconto máx. %) |
| `usuario_papel_unidade` | usuario_id, papel_id, unidade_id (nulo = todas) |
| `sessao_refresh` | usuario_id, dispositivo_id, token_hash, familia, expira_em, revogado_em |

## 2. Catálogo

| Tabela | Campos principais |
|---|---|
| `categoria` | nome, ordem, ativa, parent_id |
| `produto` | categoria_id, nome, descricao, codigo_interno, codigo_barras, preco_base, custo_estimado, tempo_preparo_min, tipo (SIMPLES, COMPOSTO, COMBO), ativo, ncm, cfop_padrao, cst_csosn, origem |
| `produto_unidade` | produto_id, unidade_id, preco, disponivel, setor_producao_id (preço/disponibilidade por unidade) |
| `produto_variacao` | produto_id, nome (ex.: tamanho), preco_delta/preco |
| `grupo_opcao` | produto_id, nome, min, max, obrigatorio, tipo (ESCOLHA, ADICIONAL, REMOCAO, PONTO) |
| `opcao` | grupo_id, nome, preco_delta, insumo/ficha_delta opcional, ativa |
| `combo_item` | combo_id, produto_id, qtd, grupo_substituicao |
| `produto_alergenico` | produto_id, alergenico |
| `produto_nutricional` | produto_id, valores (jsonb) |
| `cardapio` | unidade_id, nome, canal, horarios (jsonb), ativo |
| `cardapio_item` | cardapio_id, produto_id, ordem, destaque |
| `promocao` | regra (jsonb), vigencia, limites_uso |
| `setor_producao` | unidade_id, nome (COZINHA, CHAPA, BAR, PIZZARIA, SOBREMESA) |

Meio a meio de pizza: item de pedido com duas `sabor_ref` e regra de preço (maior, média ou soma proporcional) configurável por produto.

## 3. Estoque

| Tabela | Campos principais |
|---|---|
| `unidade_medida` | codigo (g, kg, ml, l, un), grandeza |
| `conversao_unidade` | de, para, fator, insumo_id (opcional) |
| `insumo` | nome, unidade_base, estoque_minimo, perecivel, custo_medio |
| `insumo_unidade_estoque` | insumo_id, unidade_id, saldo, minimo (saldo materializado) |
| `lote` | insumo_id, codigo, validade, qtd_inicial, custo_unit |
| `estoque_movimento` | insumo_id, unidade_id, lote_id, tipo (ENTRADA, SAIDA_VENDA, AJUSTE, PERDA, DESPERDICIO, TRANSFERENCIA, ESTORNO), qtd, custo_unit, origem_tipo/origem_id, motivo, usuario_id, operation_id (unique) — **append-only** |
| `ficha_tecnica` | produto_id (ou opcao_id), versao, rendimento, vigencia |
| `ficha_tecnica_item` | ficha_id, insumo_id, qtd, unidade_id, perda_pct |
| `inventario` / `inventario_item` | contagem, diferença, aprovação |
| `fornecedor` | nome, cnpj, contato, prazo |
| `compra` / `compra_item` | fornecedor_id, nf, itens, custo, recebida_em |

## 4. Pedido, salão, caixa

| Tabela | Campos principais |
|---|---|
| `mesa` | unidade_id, setor_salao_id, numero, posicao (x,y), capacidade, estado |
| `comanda` | unidade_id, mesa_id (nulo), identificador, responsavel_id, aberta_em, fechada_em |
| `pedido` | unidade_id, numero (sequência por unidade/dia), canal (BALCAO, MESA, COMANDA, RETIRADA, DELIVERY, GARCOM, TOTEM, CARDAPIO), estado, mesa_id, comanda_id, cliente_id, operador_id, dispositivo_id, subtotal, desconto, acrescimo, taxa_servico, taxa_entrega, total, operation_id (unique) |
| `pedido_item` | pedido_id, produto_id, variacao_id, qtd, preco_unit, estado, setor_id, observacao, destino_conta (para divisão) |
| `pedido_item_opcao` | item_id, opcao_id, nome_snapshot, preco_delta, tipo |
| `pedido_evento` | pedido_id, tipo, payload (jsonb), usuario_id, aprovado_por, motivo, ocorrido_em — **append-only** |
| `caixa_sessao` | unidade_id, dispositivo_id, operador_id, aberta_em, fechada_em, saldo_inicial, saldo_contado, diferenca |
| `caixa_movimento` | sessao_id, tipo (SANGRIA, SUPRIMENTO, VENDA, ESTORNO), valor, motivo, aprovado_por |

Snapshots (nome/preço) no item preservam o histórico mesmo se o catálogo mudar.

## 5. Pagamento e fiscal

| Tabela | Campos principais |
|---|---|
| `pagamento` | pedido_id, caixa_sessao_id, meio (DINHEIRO, PIX, DEBITO, CREDITO, VR, VA, CARTEIRA, CASHBACK), valor, parcelas, estado, idempotency_key (unique), provedor, provedor_ref, nsu/autorizacao (não-sensíveis), bandeira, ultimos4 |
| `pagamento_evento` | pagamento_id, tipo, payload_sanitizado, ocorrido_em |
| `webhook_recebido` | provedor, event_id (unique), payload, processado_em, tentativas |
| `conciliacao_item` | pagamento_id, arquivo/ref, status, divergencia |
| `config_fiscal` | unidade_id, provedor, ambiente, serie, csc_ref, certificado_ref (referência a cofre, **não** o certificado) |
| `documento_fiscal` | pedido_id, tipo (NFCE, NFE, NFSE), numero, serie, chave, estado, protocolo, xml_ref, motivo_rejeicao, contingencia |
| `fiscal_fila` | documento_id, tentativas, proxima_tentativa |

**Nunca** armazenar PAN completo, CVV ou trilha magnética.

## 6. Delivery, clientes, fidelidade, financeiro

| Tabela | Campos |
|---|---|
| `cliente` | nome, cpf_cnpj (cifrado + hash para busca), telefone, email, nascimento, consentimentos (jsonb), anonimizado_em |
| `cliente_endereco` | cliente_id, endereco, geo |
| `zona_entrega` | unidade_id, geometria/cep_faixas, taxa, tempo_estimado, pedido_minimo |
| `entrega` | pedido_id, entregador_id, estado, saiu_em, entregue_em |
| `fidelidade_conta` / `fidelidade_movimento` | saldo pontos/cashback; ledger append-only com origem e expiração |
| `cupom` / `cupom_uso` | regra, limite por cliente/total, vigência; uso único por pedido (unique) |
| `conta_financeira` | tipo (PAGAR, RECEBER), categoria_id, centro_custo_id, valor, vencimento, pago_em, origem |
| `categoria_financeira`, `centro_custo` | hierarquia |
| `fechamento_diario` / `fechamento_mensal` | totais congelados, conferência |

## 7. AR/3D

| Tabela | Campos |
|---|---|
| `modelo_3d` | produto_id, nome, estado (ENVIADO, VALIDANDO, OTIMIZANDO, PRONTO, REJEITADO), versao |
| `modelo_3d_arquivo` | modelo_id, papel (GLB_ORIGINAL, GLB_OTIMIZADO, USDZ, POSTER), storage_key, bytes, sha256 |
| `modelo_3d_metricas` | triangulos, texturas, bytes_otimizado, relatorio_validacao (jsonb), escala_real_cm |

## 8. Transversais

`auditoria_evento` (ator, ação, entidade, antes/depois mascarados, IP, dispositivo; append-only, particionada por mês); `sync_operacao` (device_id, operation_id unique, resultado); `outbox_evento` (publicação confiável para WebSocket/integrações); `arquivo` (referência a object storage); `notificacao`.

## 9. Relações críticas (ER simplificado)

```mermaid
erDiagram
  TENANT ||--o{ EMPRESA : tem
  EMPRESA ||--o{ UNIDADE : tem
  UNIDADE ||--o{ DISPOSITIVO : possui
  UNIDADE ||--o{ PEDIDO : recebe
  PEDIDO ||--|{ PEDIDO_ITEM : contem
  PEDIDO_ITEM ||--o{ PEDIDO_ITEM_OPCAO : personaliza
  PEDIDO ||--o{ PAGAMENTO : quitado_por
  PEDIDO ||--o{ DOCUMENTO_FISCAL : gera
  PEDIDO ||--o{ PEDIDO_EVENTO : registra
  PRODUTO ||--o{ PEDIDO_ITEM : vendido_em
  PRODUTO ||--o| FICHA_TECNICA : possui
  FICHA_TECNICA ||--|{ FICHA_TECNICA_ITEM : consome
  INSUMO ||--o{ FICHA_TECNICA_ITEM : usado_em
  INSUMO ||--o{ ESTOQUE_MOVIMENTO : movimenta
  PRODUTO ||--o{ MODELO_3D : exibido_por
```

## 10. Mapeamento do legado

| Legado | Destino |
|---|---|
| `usuarios` | `usuario` + `usuario_papel_unidade` (ADMIN→Administrador, GERENTE→Gerente, VENDEDOR→Caixa) |
| `categorias` | `categoria` |
| `produtos` (`qtd`) | `produto` (venda) + `insumo`/`estoque` (saldo); `qtd` deixa de ser atributo do produto |
| `clientes` (`contato`) | `cliente` (telefone/e-mail separados) |
| `vendas`/`itens_venda` | `pedido`/`pedido_item` + `pagamento`; dados históricos migráveis só se houver base real |
