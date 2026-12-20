# Integrações Externas e Homologações

> **Aviso de honestidade:** nesta fase **não consultei a documentação oficial** de nenhum provedor. Tudo que é afirmado sobre provedores específicos vem do `Markdown_colado.md` e está marcado *(a confirmar)*. A pesquisa oficial é a primeira tarefa de cada item abaixo, antes de escrever adaptador. Nada aqui está homologado.

## 1. Regra de ouro

- Nenhuma aprovação de pagamento ou autorização fiscal é simulada como real. Sandbox/homologação do provedor é permitido, **rotulado** (`ambiente=SANDBOX` visível na UI e no comprovante, e bloqueado por configuração em produção).
- Cada integração entrega: **porta + adaptador + configuração + testes em sandbox (quando o provedor oferecer) + documentação + lista de dependências externas**. Sem credencial ou homologação, o status é *Dependente de terceiro*, não *Concluída*.

## 2. Ações para iniciar já (caminho crítico, paralelo ao código)

| # | Ação | Dono | Observação |
|---|---|---|---|
| 1 | Definir o **adquirente/SmartPOS-alvo** do piloto | Negócio | Define SDK, hardware e processo de homologação |
| 2 | Cadastro no portal de desenvolvedor do adquirente escolhido (o Markdown cita o portal da Rede) *(a confirmar)* e levantar requisitos de homologação, prazos e equipamento de teste | Negócio + Tech | Prazo desconhecido; o Markdown estima "semanas/meses" |
| 3 | Avaliar **TEF multiadquirente** como atalho (o Markdown cita Connect TEF) *(a confirmar)*: modelo (PinPad/SmartPOS), custo, certificação | Tech | Comparar com SDK direto |
| 4 | Abrir **CNPJ** da operação (se não existir) e conta nos portais | Negócio | Necessário para contratos e nota do SaaS |
| 5 | Pedir **conta de homologação** a 2–3 provedores fiscais e testar NFC-e na UF do piloto | Tech | Comparar cobertura, preço, suporte, contingência |
| 6 | Obter **certificado A1 de teste** e definir fluxo seguro de upload/renovação | Tech | Nunca em texto no banco |
| 7 | Escolher **PSP/Pix** e abrir conta sandbox | Negócio + Tech | Pix dinâmico, webhooks, conciliação |
| 8 | Escolher **restaurante-piloto** e fotografar/modelar 3–5 pratos reais para AR | Negócio | Valida o fluxo 3D com ativos reais |
| 9 | Contratar canal WhatsApp Business (API oficial ou provedor) se notificações forem requisito | Negócio | Custo por conversa |
| 10 | Políticas LGPD: encarregado, política de privacidade, contratos de operador | Jurídico | Antes de coletar dados reais |

## 3. Pagamentos

### 3.1 Porta (`PaymentGateway`)

`criar(intent)` · `consultar(id)` · `confirmar/capturar(id)` · `cancelar(id)` · `estornar(id, valor)` · `tratarWebhook(payload, assinatura)`; sempre com `Idempotency-Key`; resposta normalizada (estado, NSU/autorização não-sensíveis, bandeira, últimos 4). Falhas e *timeouts* resultam em estado `INCERTO` com consulta posterior (nunca "assume aprovado" nem "assume negado").

### 3.2 Matriz de provedores

| Provedor | Uso previsto | Pontos a confirmar na documentação oficial | Status |
|---|---|---|---|
| Rede/Itaú | SmartPOS Android (SDK) e/ou e-commerce | Existência e licença do SDK, homologação, prazo, equipamentos aceitos *(a confirmar; Markdown cita portal do desenvolvedor)* | Dependente de terceiro |
| TEF multiadquirente (ex.: Connect TEF) | Atalho para cartão no desktop/SmartPOS | Modelo de integração, certificação, custo, suporte a SmartPOS *(a confirmar)* | A avaliar |
| Stone, Cielo, PagBank | Alternativas de SmartPOS/PSP | SDK público? Terminal obrigatório? Taxas? Programa de parceiros? | A avaliar |
| Mercado Pago | Pix/QR e link de pagamento; point | Cobertura, webhooks, ambiente de testes | A avaliar |
| PSP de Pix (banco/PSP) | Pix dinâmico no cardápio/totem | API Pix do BCB via PSP, expiração, webhook, devolução | A avaliar |
| Vale-refeição/alimentação | VR/VA | Normalmente via adquirente/TEF; sem integração direta pública presumida | A avaliar |

Não presumir paridade de SDK, documentação ou prazo de homologação entre eles.

### 3.3 Cartão e segurança
Cartão presencial: somente via SDK/TEF do provedor (PinPad/terminal); o sistema recebe apenas resultado e metadados não-sensíveis. Cartão on-line (cardápio/totem): campos hospedados/tokenização do provedor; o backend nunca vê PAN/CVV. Escopo PCI do projeto deve permanecer o mínimo (a validar com o provedor).

### 3.4 Testes obrigatórios (sandbox)
Aprovação, negação, timeout seguido de consulta, webhook duplicado, webhook fora de ordem, estorno parcial/total, mesma `Idempotency-Key` repetida, concorrência de dois pagamentos no mesmo pedido, conciliação com divergência.

## 4. Fiscal

### 4.1 Porta (`FiscalGateway`)
`emitir(documento)` · `consultar(ref)` · `cancelar(ref, motivo)` · `inutilizar(faixa)` · `reenviar(ref)` · `baixarXml/Danfe(ref)`; idempotência por `ref` interna; fila com reenvio e estado visível ao operador (`PENDENTE`, `AUTORIZADO`, `REJEITADO`, `CONTINGENCIA`, `CANCELADO`).

### 4.2 Provedores candidatos *(a confirmar)*
Focus NFe, Nuvem Fiscal, PlugNotas/TecnoSpeed (indicados no Markdown). Critérios de decisão: cobertura NFC-e por UF do piloto, NF-e/NFS-e por município, ambiente de homologação gratuito, modelo multi-tenant/white-label, preço por documento, SLA e suporte, tratamento de contingência, retenção de XML, API de certificado.

### 4.3 Regras
- **Não inventar regra fiscal.** NCM, CFOP, CST/CSOSN, alíquotas e contingência são validados na documentação oficial (SEFAZ/Confaz/provedor) e por **contador** do piloto.
- A venda não é bloqueada pela indisponibilidade fiscal: segue o modo de contingência aplicável à UF, com reenvio.
- O módulo **só pode ser chamado de "homologado"** após emissão real autorizada em ambiente de homologação da SEFAZ e validação do contador; produção depende do credenciamento da empresa e de CSC/ID do CSC.
- Responsabilidade tributária por produto/loja fica na configuração do cliente; o sistema valida consistência, não define a tributação.

## 5. Pix
Pix dinâmico (cobrança com QR e `txid`), expiração, webhook de confirmação assinado, devolução e conciliação. Em offline, Pix **não** é confirmável: o PDV exibe como indisponível.

## 6. Delivery e marketplaces
Entrega própria faz parte do escopo. Integração com iFood/Rappi etc. depende de contrato e acesso à API do parceiro; **não criar integração fictícia**. Registrar como *Dependente de terceiro* até haver credenciais e termos.

## 7. Notificações
E-mail transacional (SMTP/serviço), WhatsApp (API oficial ou provedor homologado), push/WebSocket. Templates aprovados, opt-in registrado (LGPD).

## 8. Impressoras e periféricos
ESC/POS via agente local (desktop) e SDK do SmartPOS (impressora térmica integrada). Dependência de modelos específicos; prova de conceito antes de fechar a decisão desktop (ADR-005).

## 9. Armazenamento e CDN (AR)
Object storage compatível com S3 + CDN, URLs assinadas, limites de tamanho. Fornecedor a escolher por custo/região.

## 10. Quadro de status (inicial)

| Integração | Adaptador | Sandbox | Produção | Status |
|---|---|---|---|---|
| Pagamento – Pix (PSP) | Não iniciado | Depende de conta | Depende de contrato | Não implementada |
| Pagamento – cartão SmartPOS | Não iniciado | Depende de SDK/equipamento | Depende de homologação | Dependente de terceiro |
| Pagamento – TEF | Não iniciado | Depende de contrato | Depende de certificação | Dependente de terceiro |
| Fiscal – NFC-e | Não iniciado | Depende de conta de homologação | Depende de credenciamento | Dependente de terceiro |
| Fiscal – NF-e/NFS-e | Não iniciado | — | — | Não implementada |
| WhatsApp | Não iniciado | — | — | Dependente de terceiro |
| Marketplaces | — | — | — | Não implementada |
