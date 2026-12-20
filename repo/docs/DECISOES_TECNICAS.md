# Decisões Técnicas (ADRs resumidos)

Formato: contexto → decisão → consequências. Status: **Proposta** até revisão.

**ADR-001 — Backend permanece em Java/Spring Boot.** O Markdown sugeriu NestJS; o prompt e a equipe preferem Java. Decisão: manter Java 17+ e Spring Boot (atualizar para linha suportada), sem migração. *Consequência:* não existe "core TS compartilhado" no servidor; o contrato OpenAPI faz a ponte.

**ADR-002 — Monólito modular, banco único com `tenant_id` + RLS.** Evita microsserviços prematuros e esquema-por-tenant (custo operacional alto para muitos clientes pequenos). *Consequência:* disciplina de isolamento por teste e RLS; migrar um tenant grande para banco próprio fica possível depois.

**ADR-003 — UUID v7 como chave primária.** Necessário para criação offline e deduplicação. *Consequência:* migração do modelo `Long IDENTITY` (sem dados de produção a preservar, a confirmar com o time).

**ADR-004 — Flyway no lugar de `ddl-auto=update`.** Esquema versionado e auditável. `ddl-auto=validate` em todos os ambientes.

**ADR-005 — Desktop: PWA primeiro, Tauri se necessário, Electron descartado.** Hardware modesto, baixo consumo. Impressão via agente local. *Risco:* periféricos (gaveta, balança, TEF por PinPad USB) podem forçar Tauri; decidir após prova de conceito de impressão.

**ADR-006 — Regras de negócio no servidor; clientes offline com subconjunto validado por testes de contrato.** Rejeita o "core TypeScript compartilhado" por incompatibilidade com Kotlin nativo. Casos de teste dourados (JSON) rodam no backend, no Android e no PWA para impedir divergência de cálculo.

**ADR-007 — Pagamento e fiscal por adaptadores; um provedor de cada na primeira entrega.** Escolha final depende de documentação oficial, cotação e contrato (ver `INTEGRACOES.md`). Nenhuma aprovação simulada: sandbox rotulado.

**ADR-008 — AR como módulo próprio com `<model-viewer>`.** Cobre WebXR, Scene Viewer e Quick Look sem app. Three.js/R3F só se houver necessidade de cena customizada. *Risco:* qualidade/peso dos modelos e compatibilidade iOS (USDZ); validar em aparelhos reais.

**ADR-009 — Autenticação web por cookie HttpOnly via BFF; dispositivos por credencial própria.** Remove token de `localStorage`.

**ADR-010 — Contrato OpenAPI como fonte única; cliente TS gerado.** Ataca a causa raiz dos 11 descompasos de contrato encontrados.

**ADR-011 — Tempo: `Instant` (UTC) no armazenamento; fuso do estabelecimento na apresentação.**

**ADR-012 — Marca centralizada.** `product.name`/tema em configuração e `packages/config`; remoção do nome provisório do código de negócio e do pacote `br.ifsp`.

**ADR-013 — Remoções de dependência:** iText 5 (AGPL, sem uso), H2 em runtime, devtools fora de dev, pacotes Radix e libs não usadas. Inclusões novas só com justificativa (Flyway, Testcontainers, Redis client, Micrometer, ArchUnit, gltf-transform no pipeline AR).

**ADR-014 — E-mail único na plataforma (Fase 0).** O login não pede a empresa. Simplifica o acesso; se um funcionário precisar atuar em duas empresas, será preciso evoluir (login com empresa ou vínculo N:N usuário↔tenant).

**ADR-015 — Sem Lombok e sem MapStruct.** Mapeamento manual e getters explícitos: elimina recursão de `toString/hashCode` em entidades JPA e magia de compilação. Substitui parte da ADR-013.

**ADR-016 — Sessão: access JWT de 10 min em memória + refresh opaco em cookie HttpOnly com rotação.** Variação da ADR-009 que dispensa o BFF por enquanto. Reuso de refresh token revoga a família inteira (janela de tolerância de 10 s para corridas do cliente).

**ADR-017 — Isolamento por construção.** Repositórios de entidades de tenant estendem apenas `Repository` e só declaram métodos com `tenantId`; FKs compostas `(tenant_id, id)` no banco. RLS do PostgreSQL fica para a Fase 1, com teste (substitui parte da ADR-002 até lá).

**ADR-018 — Spring Boot 3.5.x na Fase 0.** Escolhido por familiaridade com as APIs, **não** por ser a versão mais nova. Migrar para a linha 4.x é uma tarefa explícita (F-05b).

## Decisões pendentes (precisam de você)

1. Qual **adquirente/SmartPOS** é o alvo do primeiro piloto (define SDK, homologação e hardware)?
2. Qual **provedor fiscal** (Focus NFe, Nuvem Fiscal, PlugNotas) após cotação e teste em homologação?
3. **UF** do restaurante-piloto (regras de NFC-e e contingência são estaduais).
4. Existe **dado real a preservar** no banco atual, ou o novo modelo pode ser criado do zero?
5. Tamanho e disponibilidade da **equipe** (define o corte de piloto).
6. Nome da marca e domínio (não bloqueante; apenas configuração).
