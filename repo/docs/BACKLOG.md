# Backlog Priorizado

Prioridade: **P0** bloqueia tudo (segurança/fundação) · **P1** piloto · **P2** pós-piloto · **P3** desejável.
Tamanho: S (≤2 dias) · M (≈1 semana) · L (≈2–3 semanas) · XL (>1 mês). Tamanhos são relativos e dependem da equipe.
Status inicial de **todos** os itens: *Não implementado* (exceto onde indicado "parcial" por existir base no legado).

## Épico F — Fundação e segurança (Fase 0)

> **Status em 13/11/2026:** F-01, F-03, F-06, F-08, F-09, F-11, F-12, F-14, F-16 implementados; F-02, F-04, F-05, F-07, F-10, F-13, F-15, F-17 parciais. **Nada aqui está "concluído e testado"**: o backend não foi compilado e os testes não foram executados (ver `FASE0_RELATORIO.md`). Novos itens: **F-05b** migrar para Spring Boot 4.x · **F-07b** RLS do PostgreSQL com teste · **F-10b** rate limit distribuído (Redis) · **F-15b** BFF/middleware de rota.

| ID | Item | Pri | Tam | Depende de | Aceite resumido |
|---|---|---|---|---|---|
| F-01 | Fechar `/auth/register` público; criação de usuário só por papel autorizado; rejeitar `role` vindo do cliente | P0 | S | — | Teste: anônimo não cria usuário; não eleva papel |
| F-02 | Remover segredos do repositório e histórico; rotacionar credenciais; variáveis de ambiente; `.gitignore`; segredo JWT obrigatório sem default | P0 | S | — | Scanner de segredos limpo; app não sobe sem segredo |
| F-03 | Corrigir `mvnw` (.mvn), build reproduzível, CI (build+test+scan) | P0 | S | — | Pipeline verde em clone limpo |
| F-04 | Docker/compose (Postgres, Redis, MinIO), perfis dev/test/prod | P0 | M | F-03 | `docker compose up` sobe ambiente |
| F-05 | Atualizar Spring Boot/springdoc/dependências; remover H2/iText/devtools de runtime | P0 | M | F-03 | Sem advisories críticos |
| F-06 | Flyway + `ddl-auto=validate`; esquema base com UUID v7 e `tenant_id` | P0 | L | F-04 | Migrations aplicam do zero e em CI |
| F-07 | Tenant/empresa/unidade, `TenantContext`, `@TenantId`, RLS | P0 | L | F-06 | Testes multi-tenant: A nunca acessa B |
| F-08 | IAM: usuários, papéis, permissões, access+refresh com rotação, revogação, claims de tenant | P0 | L | F-07 | Fluxos de login/refresh/logout/revogação testados |
| F-09 | RBAC aplicado em todos os endpoints + testes de matriz | P0 | M | F-08 | Cada permissão tem teste permitido/negado |
| F-10 | Brute force/rate limit, CORS por configuração, headers de segurança, Swagger fechado em prod | P0 | M | F-08 | Testes de limite e de CORS |
| F-11 | Tratamento de erros padronizado (RFC 7807), validação Bean Validation em todos os DTOs, sem vazamento de mensagem interna | P0 | M | — | 400/401/403/404/409 corretos; sem 500 por validação |
| F-12 | Auditoria (eventos imutáveis) e logs estruturados (traceId/tenantId, sem PII) | P0 | M | F-07 | Eventos sensíveis auditados |
| F-13 | Actuator/Micrometer/health; Sentry | P1 | S | F-04 | Métricas e health expostos (internos) |
| F-14 | OpenAPI como contrato; cliente TS gerado; teste de contrato em CI | P0 | M | F-11 | Mudança de API quebra build do frontend se incompatível |
| F-15 | Frontend: auth por cookie HttpOnly/BFF, middleware de rotas, remover localStorage, remover libs sem uso, fontes locais, `ignoreBuildErrors` off | P0 | M | F-08, F-14 | Sem token em JS; build offline funciona |
| F-16 | Marca centralizada (`packages/config`), renomear pacote/artefatos | P1 | S | — | Mudar nome em um lugar |
| F-17 | Monorepo pnpm (apps/admin, apps/menu, apps/totem, packages/*) | P1 | M | F-14 | Build por app |
| **G0** | **Gate de Segurança** | P0 | — | F-01…F-15 | Critérios do `ROADMAP.md` |

## Épico C — Catálogo e clientes (Fase 1)

| ID | Item | Pri | Tam | Depende | Aceite |
|---|---|---|---|---|---|
| C-01 | Produtos/categorias (migrar do legado, parcial) com preço por unidade, ativo, tempo de preparo, imagem | P1 | M | F-07 | CRUD com autorização e testes |
| C-02 | Variações, grupos de opções (adicionais, remoções, pontos), regras min/max | P1 | L | C-01 | Preço e pedido refletem opções |
| C-03 | Combos/kits e pizza meio a meio | P2 | L | C-02 | Preço e baixa corretos |
| C-04 | Cardápios, disponibilidade e horários | P1 | M | C-01 | Item esgotado some do PDV/cardápio |
| C-05 | Clientes (LGPD: consentimento, cifra de CPF) | P1 | M | F-07 | Exportar/excluir titular |
| C-06 | Alergênicos e informações nutricionais | P2 | S | C-01 | Exibidos no cardápio |

## Épico E — Estoque e fichas técnicas

| ID | Item | Pri | Tam | Depende | Aceite |
|---|---|---|---|---|---|
| E-01 | Insumos, unidades e conversões | P1 | M | F-06 | Conversão testada |
| E-02 | Ledger de movimentos + saldo + concorrência | P1 | L | E-01 | Teste de concorrência sem saldo inconsistente |
| E-03 | Fichas técnicas e baixa na venda/preparo; estorno compensatório | P1 | L | E-02, P-02 | Hambúrguer baixa 150 g de carne etc. |
| E-04 | Custo médio, CMV, margem por produto | P1 | M | E-03 | Valores conferem com planilha de teste |
| E-05 | Lotes/validade, inventário, perdas/desperdício, alertas de mínimo | P2 | L | E-02 | Alertas e inventário aprovados |
| E-06 | Compras e fornecedores | P2 | M | E-02 | Entrada via compra |

## Épico P — Pedido, caixa, PDV, salão, cozinha

| ID | Item | Pri | Tam | Depende | Aceite |
|---|---|---|---|---|---|
| P-01 | Caixa: abertura, fechamento, sangria, suprimento, conferência | P1 | M | F-09 | Diferença calculada e auditada |
| P-02 | Pedido/venda com máquina de estados, itens, descontos/acréscimos/taxa, eventos imutáveis | P1 | L | C-02, P-01 | Venda finalizada só muda por evento compensatório |
| P-03 | Cancelamento, devolução, estorno com aprovação de supervisor | P1 | M | P-02 | Trilha completa |
| P-04 | PDV web (venda rápida, busca, código de barras, multi-pagamento, reimpressão) | P1 | L | P-02 | Fluxo balcão E2E (Playwright) |
| P-05 | Mesas/setores/mapa visual, comandas, transferência de mesa/itens, agrupamento, divisão de conta, taxa de serviço | P1 | XL | P-02 | Fluxo do garçom E2E |
| P-06 | App/PWA do garçom | P1 | L | P-05 | Pedido pelo celular chega à cozinha |
| P-07 | KDS em tempo real (WebSocket), setores, estados, histórico | P1 | L | P-02 | Pedido aparece sem recarregar; roteamento por setor |
| P-08 | Notificação de pedido pronto ao garçom | P1 | S | P-07 | Entrega do evento testada |

## Épico G — Pagamentos e fiscal (dependente de terceiros)

| ID | Item | Pri | Tam | Depende | Aceite |
|---|---|---|---|---|---|
| G-01 | Porta `PaymentGateway`, estados, idempotência, webhooks, reprocessamento | P1 | L | P-02 | Testes de idempotência/webhook |
| G-02 | Adaptador Pix (PSP escolhido) em sandbox | P1 | L | G-01 | Pix sandbox conciliado; rotulado como sandbox |
| G-03 | Adaptador cartão (SmartPOS/TEF alvo) | P1 | XL | G-01, H-01 | **Dependente de terceiro** até credenciais/equipamento |
| G-04 | Conciliação e relatório de divergências | P2 | M | G-01 | Divergência detectada |
| G-05 | Porta `FiscalGateway` + adaptador NFC-e (homologação) | P1 | XL | P-02, H-02 | **Dependente de terceiro**; XML/DANFE armazenados |
| G-06 | Fila fiscal, reenvio, contingência, cancelamento, inutilização | P1 | L | G-05 | Venda continua com fiscal fora |
| G-07 | Config fiscal por unidade, cofre de certificado A1 | P1 | M | G-05 | Certificado nunca em texto |
| G-08 | NF-e e NFS-e | P3 | XL | G-05 | Conforme município/UF |

## Épico H — Homologações e trilhas externas (começam na Fase 0)

| ID | Item | Pri | Tam | Aceite |
|---|---|---|---|---|
| H-01 | Escolher adquirente-alvo; cadastro no portal; levantar requisitos, prazos e equipamento | P0 | M | Checklist e cronograma documentados |
| H-02 | Contas de homologação em 2–3 provedores fiscais; teste NFC-e na UF do piloto; decisão | P0 | M | Matriz comparativa + escolha |
| H-03 | Avaliação TEF multiadquirente | P1 | S | Parecer |
| H-04 | Certificado A1 de teste e fluxo de upload seguro | P1 | S | Fluxo definido |
| H-05 | Restaurante-piloto e levantamento de processos; ativos 3D reais | P0 | M | Piloto confirmado |
| H-06 | LGPD: política de privacidade, bases legais, contratos | P1 | M | Documentos revisados por jurídico |

## Épico D — Dispositivos e offline

| ID | Item | Pri | Tam | Depende | Aceite |
|---|---|---|---|---|---|
| D-01 | Protocolo de sync (`/sync/batch`, idempotência, versões) | P1 | L | P-02 | Duplicata rejeitada, sem perda |
| D-02 | PDV desktop (PWA offline, IndexedDB/outbox) | P1 | L | D-01, P-04 | Venda offline sincroniza |
| D-03 | Impressão ESC/POS (agente local) + prova de conceito Tauri | P1 | M | P-04 | Comprovante impresso |
| D-04 | App SmartPOS Kotlin (Room, outbox, WorkManager) | P2 | XL | D-01, G-03 | Operação offline em aparelho de entrada |
| D-05 | Testes de queda de rede, concorrência e conflitos | P1 | M | D-01 | Cenário "internet cai" aprovado |

## Épico W — Canais de venda

| ID | Item | Pri | Tam | Depende | Aceite |
|---|---|---|---|---|---|
| W-01 | Cardápio público SSR por loja (tema, categorias, busca, carrinho) leve para 3G | P1 | L | C-04 | Lighthouse/orçamento de peso definido e cumprido |
| W-02 | QR por mesa; pedido pelo cliente; acompanhamento | P1 | M | W-01, P-07 | Fluxo QR→cozinha E2E |
| W-03 | Pagamento on-line (Pix/cartão tokenizado) | P2 | L | G-02 | Pedido pago libera para cozinha |
| W-04 | Retirada e delivery próprio (zonas, taxas, entregador, status) | P2 | XL | P-02 | Fluxo de entrega testado |
| W-05 | Totem em modo quiosque (proteção de SO, sessão abandonada, impressão de senha) | P2 | XL | W-03, D-03 | Teste de quiosque em hardware |

## Épico R — Realidade aumentada (módulo `ar`)

| ID | Item | Pri | Tam | Depende | Aceite |
|---|---|---|---|---|---|
| R-00 | **Spike:** 3–5 modelos reais no `<model-viewer>`; testar Android/iOS/aparelhos modestos; medir peso | P1 | S | H-05 | Relatório de compatibilidade e orçamento de tamanho |
| R-01 | Modelo de dados e storage; upload com limites | P2 | M | F-06 | Upload validado |
| R-02 | Validação e otimização assíncrona (triângulos, texturas, Draco/Meshopt/KTX2) | P2 | L | R-01 | GLB dentro do orçamento |
| R-03 | Visualizador 3D no cardápio + AR (Scene Viewer/Quick Look/WebXR) + fallbacks | P2 | L | W-01, R-02 | AR real em aparelhos reais; fallback verificado |
| R-04 | Gestão no admin (associar a produto, versões, pré-visualização) | P2 | M | R-01 | Fluxo de cadastro completo |

## Épico K — Financeiro, relatórios, fidelidade

| ID | Item | Pri | Tam | Depende | Aceite |
|---|---|---|---|---|---|
| K-01 | Relatórios básicos (faturamento, ticket, por produto/categoria/operador/canal) | P1 | M | P-02 | Valores batem com testes |
| K-02 | Exportação CSV/Excel/PDF (licença compatível, ex.: substituir iText 5) | P2 | M | K-01 | Arquivos válidos |
| K-03 | Financeiro: contas a pagar/receber, fluxo de caixa, fechamentos | P2 | L | G-01 | Saldo ≠ faturamento ≠ lucro, conceitos separados |
| K-04 | DRE gerencial simplificada, CMV, desperdício | P2 | M | E-04, K-03 | Conferido com contador |
| K-05 | Fidelidade: pontos, cashback, cupons com antiabuso | P3 | L | P-02 | Testes de abuso (reuso, concorrência) |
| K-06 | Promoções e aniversariantes | P3 | M | K-05 | Regras aplicadas no servidor |

## Épico Q — Qualidade e consolidação

| ID | Item | Pri | Tam | Aceite |
|---|---|---|---|---|
| Q-01 | Suíte E2E: QR→pagamento→cozinha→status; garçom: mesa→3 pedidos→transferir→dividir→fechar | P1 | L | Verde em CI |
| Q-02 | Testes de carga e de concorrência (estoque, pagamentos) | P2 | M | Metas definidas e cumpridas |
| Q-03 | Revisão OWASP ASVS/Top 10 e pentest | P2 | L | Achados críticos zerados (Gate G7) |
| Q-04 | Backup, restauração testada, runbook, rollback | P1 | M | Restauração comprovada |
| Q-05 | Piloto 30–60 dias e correções | P2 | L | Relatório de piloto |

## Ordem sugerida das primeiras 10 tarefas

F-01 → F-02 → F-03 → F-11 (rápidas, destravam o resto) · H-01, H-02, H-05 (iniciar em paralelo) · F-04 → F-06 → F-07 → F-08.
