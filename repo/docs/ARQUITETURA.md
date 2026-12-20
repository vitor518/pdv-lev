# Arquitetura Recomendada

Status: **proposta para revisão**. Nada abaixo foi implementado.

## 1. Princípios

1. **Monólito modular** em Java/Spring Boot, com fronteiras de módulo verificadas por teste (ArchUnit ou Spring Modulith, a avaliar). Extração de serviço só com necessidade medida.
2. **Backend é a autoridade** das regras de negócio, de preço, de estoque e de permissão. Clientes (web, SmartPOS, totem) nunca decidem preço nem tenant.
3. **Tenant vem do token autenticado**, nunca do corpo da requisição.
4. **Offline-first nos dispositivos de venda**, com IDs gerados no cliente e operações idempotentes.
5. **Integrações externas atrás de portas (adaptadores)**: pagamento, fiscal, notificação, armazenamento.
6. Nome/marca centralizados em configuração (`product.name`, tema, logotipo); nada de "StockPro" em código de negócio.

## 2. Visão geral

```
Clientes                         Backend (monólito modular)                 Externos
-------------------              --------------------------------           ---------------
Cardápio público (SSR) ─┐        API REST /v1 (OpenAPI)                     PSPs / Pix
Admin web (Next.js)    ─┤        WebSocket/STOMP (KDS, salão, status)       Adquirente / TEF
PDV desktop (PWA/Tauri)─┼──TLS──▶ Módulos: iam, tenant, catalogo, estoque,  Provedor fiscal
Garçom (PWA)           ─┤        pedido, salao, pagamento, fiscal, caixa,   WhatsApp/e-mail
KDS (web kiosk)        ─┤        delivery, financeiro, fidelidade, ar,      Storage de objetos
Totem (kiosk)          ─┤        relatorio, notificacao, auditoria
SmartPOS (Kotlin)      ─┘              │            │            │
                                  PostgreSQL     Redis        Object storage (GLB/USDZ/imagens)
```

## 3. Módulos do backend

Pacote por módulo (`br.<org>.<produto>.<modulo>`), cada um com `api` (DTOs/ports públicos), `domain`, `application`, `infra`. Dependências somente via `api`.

| Módulo | Responsabilidade | Depende de |
|---|---|---|
| `iam` | Usuários, papéis, permissões, sessões, refresh tokens, MFA futuro | `tenant` |
| `tenant` | Empresa, unidade/estabelecimento, dispositivos, configurações, marca | — |
| `catalogo` | Produtos, categorias, variações, adicionais, combos, cardápios, disponibilidade | `tenant` |
| `estoque` | Insumos, unidades/conversões, lotes, ledger de movimentos, inventário, custo médio, fichas técnicas | `catalogo` |
| `pedido` | Pedido, itens, personalizações, estados, roteamento por setor | `catalogo`, `estoque` (reserva/baixa) |
| `salao` | Mesas, setores, comandas, transferência, divisão de conta | `pedido` |
| `caixa` | Abertura/fechamento, sangria, suprimento, conferência | `iam` |
| `pagamento` | Porta de pagamento, transações, idempotência, webhooks, conciliação | `pedido`, `caixa` |
| `fiscal` | Porta fiscal, configuração tributária, documentos, XML, contingência | `pedido`, `pagamento` |
| `delivery` | Endereços, zonas, taxas, entregadores, status | `pedido` |
| `cliente` / `fidelidade` | Cadastro, LGPD, pontos, cashback, cupons | `tenant` |
| `financeiro` | Contas a pagar/receber, fluxo de caixa, DRE gerencial | `pagamento`, `estoque` |
| `ar` | Modelos 3D: upload, validação, otimização, armazenamento, entrega | `catalogo` |
| `relatorio` | Consultas analíticas, exportações CSV/XLSX/PDF | todos (leitura) |
| `notificacao` | E-mail, WhatsApp, push, WebSocket | — |
| `auditoria` | Trilha imutável de eventos sensíveis | transversal |
| `sync` | Recepção de lotes offline (outbox dos dispositivos), deduplicação | `pedido`, `pagamento` |

## 4. Multiempresa e isolamento

- **Modelo:** banco único, esquema único, coluna `tenant_id` em toda tabela de negócio (hierarquia: `tenant` → `empresa` → `unidade`).
- **Camadas de defesa:**
  1. `tenant_id` e `unidade_ids` autorizadas como *claims* do JWT; `TenantContext` preenchido no filtro de autenticação.
  2. Hibernate `@TenantId` (6.3+) para filtro automático nas entidades, mais testes que provam que nenhum repositório escapa.
  3. **PostgreSQL Row-Level Security** com `SET LOCAL app.tenant_id` por transação (defesa em profundidade contra erro de código).
  4. Testes multi-tenant obrigatórios em CI (usuário do tenant A tenta ler/alterar cada recurso do tenant B: espera 404).
- Cache, filas e canais WebSocket sempre com o tenant na chave.
- Cardápio público identifica a loja por *slug* público, que resolve o tenant no servidor; endpoints públicos só expõem DTOs próprios e somente dados publicáveis.

## 5. Autenticação e autorização

- Access token curto (≈10–15 min) + refresh token com **rotação** e detecção de reuso; revogação por sessão/dispositivo. Armazenamento de refresh no servidor (hash).
- Web: cookies `HttpOnly; Secure; SameSite` para o admin (BFF no Next.js ou proxy), eliminando token em `localStorage`.
- Dispositivos (SmartPOS, totem, KDS): credencial de dispositivo + PIN de operador; token vinculado ao dispositivo.
- RBAC com **permissões granulares** (`pedido:cancelar`, `desconto:aplicar:ate_10`…) mapeadas a papéis configuráveis por tenant; verificação no backend por `@PreAuthorize`/serviço de políticas. Ver `MATRIZ_DE_PERMISSOES.md`.
- Ações críticas (cancelar venda finalizada, desconto acima da alçada, estorno) pedem **autorização de supervisor** (PIN/token de aprovação com registro).

## 6. Pedido, venda e rastreabilidade

- Pedido com máquina de estados explícita: `RASCUNHO → ENVIADO → EM_PREPARO → PRONTO → ENTREGUE → FECHADO`, mais `CANCELADO`. Itens têm estado próprio (KDS).
- Venda finalizada é **imutável**: correções por **eventos compensatórios** (cancelamento, estorno, devolução), cada um com autor, motivo e aprovação. Tabela de eventos append-only (`pedido_evento`), mais a trilha em `auditoria`.
- Valores monetários em `NUMERIC(14,2)` (e `NUMERIC(14,4)` para custo unitário), moeda explícita, arredondamento definido em um único componente.
- Preço, desconto e taxa **sempre recalculados no servidor**; o cliente envia intenção (item, quantidade, opções).

## 7. Estoque e fichas técnicas

- **Ledger** `estoque_movimento` (append-only): entrada, saída, ajuste, perda, transferência, estorno; saldo = soma por insumo/unidade/lote, com saldo materializado atualizado na mesma transação.
- Baixa por **ficha técnica** na transição definida (ex.: `EM_PREPARO`), com opções/adicionais que alteram insumos; cancelamento antes/depois do preparo gera movimento compensatório conforme regra (perda ou retorno).
- Concorrência: `UPDATE ... WHERE saldo >= :qtd` ou lock pessimista por insumo/unidade, com testes de concorrência. Política configurável para estoque negativo (bloquear vs. alertar).
- Custo médio ponderado por entrada; CMV derivado do ledger.

## 8. Pagamentos

Porta `PaymentGateway` (criar, consultar, confirmar, cancelar, estornar) com adaptadores por provedor/SDK. Estado da transação em máquina própria (`CRIADA → PENDENTE → AUTORIZADA → CAPTURADA | NEGADA | CANCELADA | ESTORNADA | FALHA`), `Idempotency-Key` obrigatório, webhooks assinados e reprocessáveis, conciliação diária. **Nenhum PAN/CVV é armazenado**; cartão presencial passa por SDK/TEF do provedor. Ambiente sandbox rotulado e bloqueado em produção por configuração. Detalhes em `INTEGRACOES.md`.

## 9. Fiscal

Porta `FiscalGateway` (emitir, consultar, cancelar, inutilizar, reenviar) com adaptadores de provedor. Fila de emissão com reenvio e **contingência conforme as regras oficiais da UF**, sem inventar regra. Venda nunca é bloqueada por indisponibilidade fiscal: o documento entra em fila/contingência, com estado visível. XML e DANFE armazenados no object storage com retenção legal. Certificado A1 e senha ficam em cofre de segredos (ou criptografados com chave de envelope), nunca em texto no banco.

## 10. Tempo real

Spring WebSocket (STOMP) para KDS, mapa do salão, status de pedido e notificações; **Redis pub/sub** como *broker relay* quando houver mais de uma instância. Fallback para SSE/polling em redes ruins. Eventos tenant-escopados, com reconexão e *replay* a partir do último ID de evento.

## 11. Offline e sincronização

- **Quais dispositivos:** SmartPOS Android (Room/SQLite) e PDV desktop (IndexedDB/SQLite). Garçom e KDS: PWA com cache e fila local; KDS exige conexão com o backend ou com um nó local.
- **IDs:** UUID v7 gerado no dispositivo; toda escrita carrega `device_id`, `operation_id` (idempotência) e `base_version`.
- **Outbox** local, envio em lote para `POST /v1/sync/batch`, respostas por operação (aceita/duplicada/rejeitada com motivo), retentativa com *backoff*.
- **Conflitos:** regras por entidade, não por *timestamp*. Pedidos e vendas são *append-only* (sem conflito de edição); catálogo/preço são *server-wins* com versão; estoque é ledger, então movimentos somam e o saldo negativo vira alerta tratável.
- **O que funciona offline:** abrir/fechar caixa, lançar pedido, vender em dinheiro, imprimir comprovante não fiscal, consultar catálogo em cache. **Exige conexão:** Pix dinâmico, cartão via TEF/PSP on-line, emissão fiscal normal, cupons de fidelidade (validação de saldo), mudanças de permissão.
- Teste de aceite: derrubar a rede no meio do turno, vender, religar e verificar zero pedido perdido/duplicado e estoque consistente.

## 12. Cardápio público e AR

- Cardápio: Next.js com SSR/ISR (cache por loja, revalidação por evento), bundle mínimo, imagens responsivas, *service worker* leve. Sem dependências de admin.
- **Módulo `ar` próprio** (não é enfeite do cardápio): entidade `modelo_3d` (GLB original, GLB otimizado, USDZ opcional, pôster, metadados, tamanho, contagem de triângulos, status de validação), pipeline assíncrono de validação e otimização (ex.: gltf-transform: Draco/Meshopt, texturas KTX2/WebP, limites de triângulos e MB), armazenamento em *object storage* com CDN e URLs assinadas, versionamento e vínculo N:1 com produto.
- Visualização: `<model-viewer>` (Google) lazy-loaded só na tela do prato; AR via Scene Viewer (Android) / Quick Look (iOS) / WebXR quando disponível; **fallback** automático para visualizador 3D e, por fim, para a foto. Compatibilidade de dispositivos a validar em aparelhos reais (ver backlog AR).

## 13. Frontend

Monorepo `pnpm` com apps separados por contexto de uso e pacotes compartilhados:

```
apps/admin     (backoffice + PDV web/PWA + garçom + KDS)   Next.js, rotas por grupo
apps/menu      (cardápio público, SSR)                      Next.js, bundle mínimo
apps/totem     (kiosk)                                      Next.js, modo quiosque
packages/ui    (design system/tokens do shadcn)
packages/api   (cliente TS gerado do OpenAPI)
packages/config(marca, tema, constantes)
```

Server Components para listagens e conteúdo estático; Client Components para PDV, formulários, touch e tempo real. Formulários com React Hook Form + Zod (já no `package.json`, hoje sem uso); estado global com Zustand apenas onde necessário (carrinho/PDV).

## 14. Desktop e SmartPOS

- **Desktop:** começar como **PWA em Chromium (modo quiosque)** + *print agent* local para ESC/POS; **Tauri** só se for necessário acessar hardware/periféricos que a web não alcança. Electron fica descartado por consumo de memória em PCs fracos (justificativa em ADR-005).
- **SmartPOS:** Kotlin nativo, Room, WorkManager para sync, SDK da adquirente. Cada fabricante/adquirente tem SDK e processo de homologação próprios; **não há app único multi-adquirente garantido**: começar por **um** alvo definido por contrato (ver `INTEGRACOES.md`).

## 15. Observabilidade, segurança operacional e implantação

- Logs JSON com `traceId`, `tenantId`, `deviceId`; **sem PII/dados de pagamento** em log. Actuator + Micrometer → Prometheus/Grafana; Sentry para erros (backend, web e Android). Health checks de DB, Redis e integrações. Alertas: falha de sync, fila fiscal parada, webhook sem processar.
- Segredos fora do repositório (variáveis de ambiente/secret manager), *profiles* `dev/test/prod`, Swagger fechado em produção.
- Docker multi-stage, `docker-compose` para dev (Postgres, Redis, MinIO), CI com build + testes + SAST/dependências. Flyway para migrations, backups com teste de restauração, estratégia de rollback (migrations compatíveis para frente, *blue/green* ou *rolling*).
- LGPD: base legal/finalidade por tratamento, minimização, retenção, exportação e exclusão/anonimização de titular, registro de consentimento, política de privacidade versionada.

## 16. Trilhas paralelas (não-código) que condicionam o prazo

Iniciar na Fase 0, em paralelo ao desenvolvimento: cadastro e homologação com adquirente/TEF; contrato e ambiente de homologação do provedor fiscal; CNPJ e conta de desenvolvedor; certificado A1 de teste; pesquisa de modelos 3D reais com restaurante-piloto. Ver `ROADMAP.md`.
