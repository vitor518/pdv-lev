# Roadmap

Status: **proposta**. Estimativas em tamanho relativo (S/M/L/XL), não em semanas, porque o tamanho e a disponibilidade da equipe não foram informados. O Markdown cita duas pessoas; nessa escala o escopo total do prompt não cabe em "um MVP de tudo em paralelo". Por isso há um **corte de piloto** (§2).

## 1. Princípios de ordenação

1. **Segurança e fundação antes de qualquer feature** (nada vai a ambiente acessível pela internet antes do Gate de Segurança).
2. **Trilhas externas começam no dia 1**: homologação de adquirente/TEF, contrato fiscal, certificado, piloto (ver `INTEGRACOES.md`).
3. Cada módulo só é "Concluído" com os 10 critérios do prompt (interface, backend, persistência, validação, autorização, erros, integração, testes, documentação, fluxo demonstrável).
4. MVP de pagamento, fiscal e SmartPOS começa em **sandbox com arquitetura real**, sem simular aprovação.
5. **AR é módulo próprio** (`ar`), com pipeline de arquivos, não um enfeite do cardápio.

## 2. Corte de piloto recomendado

Um restaurante real, operação balcão + salão + cozinha, uma UF, um adquirente, um provedor fiscal:

**Fundação → PDV/caixa/pedido/estoque por ficha → mesas/comandas/garçom/KDS → pagamento (Pix + cartão no alvo escolhido) → NFC-e → offline do PDV → cardápio QR.**
Totem, delivery completo, fidelidade avançada, financeiro completo, DRE e AR entram **depois** do piloto, exceto se a equipe for maior. A AR pode rodar como *spike* paralelo (prova de conceito com 3–5 modelos reais) para reduzir risco sem comprometer o caminho crítico.

## 3. Fases

### Fase 0 — Fundação e segurança *(L)*
- Corrigir S-01/S-02 (registro público, segredos), rotacionar credenciais, `.gitignore`, perfis, gestão de segredos.
- Reconstruir núcleo: tenant/empresa/unidade, UUID, Flyway, `Instant`, IAM com RBAC e refresh, handler de erros, validação, auditoria.
- Build reproduzível: Maven wrapper íntegro, Testcontainers, CI, Docker/compose, Actuator/Micrometer, logs estruturados.
- OpenAPI como contrato + cliente TS gerado; frontend: auth por cookie, middleware de rota, remover libs sem uso.
- Testes multi-tenant e de autorização desde já.
- **Gate G0 (Segurança):** sem credencial no repositório/histórico, sem rota sem autorização, testes de isolamento verdes, scanner de dependências sem críticas, build/test em CI.
- *Paralelo:* trilhas externas (cadastros, contas sandbox, contratos).

### Fase 1 — Operação comercial essencial *(L)*
Catálogo (produtos, categorias, variações, adicionais), clientes, caixa (abrir/fechar/sangria/suprimento), pedido/venda com estados e trilha, pagamentos em dinheiro e adaptador Pix sandbox, estoque (insumos, ledger), relatórios básicos, PDV web.
*Saída:* venda de balcão ponta a ponta, caixa fechando conferido.

### Fase 2 — Operação de alimentação *(XL)*
Mesas/comandas/salão, garçom (PWA), personalizações e pizza meio a meio, fichas técnicas com baixa por insumo e CMV, KDS com WebSocket e setores.
*Saída:* fluxo "garçom abre mesa → 3 pedidos → transfere item → divide conta → fecha" e "pedido chega à cozinha e muda de status" com testes E2E (Playwright).

### Fase 3 — Pagamentos reais e fiscal *(XL, dependente de terceiros)*
Adaptador de cartão (SmartPOS/TEF alvo), Pix produção-ready, conciliação, NFC-e em homologação SEFAZ via provedor, fila fiscal e contingência, comprovante/impressão.
*Saída:* transações **reais** em homologação do adquirente e NFC-e autorizada em homologação (ou o status "dependente de terceiro" explicitado).

### Fase 4 — Dispositivos e offline *(XL)*
App SmartPOS Kotlin (Room, outbox, sync), PDV desktop (PWA/Tauri), impressão, sincronização `POST /sync/batch`, testes de queda de rede e concorrência.
*Saída:* cenário "internet cai no meio do turno" aprovado sem perda/duplicidade.

### Fase 5 — Canais de venda *(L)*
Cardápio digital SSR com QR por mesa, pedido e pagamento on-line, acompanhamento, retirada e delivery próprio, totem em modo quiosque.

### Fase 6 — Recursos avançados *(L–XL)*
AR/3D (produção), fidelidade/cupons com antiabuso, financeiro (contas, fluxo de caixa, DRE gerencial), relatórios avançados e exportações, NF-e/NFS-e.

### Fase 7 — Consolidação e piloto comercial *(M–L)*
Testes de carga e de campo, revisão OWASP ASVS, backup/restauração testados, runbooks, LGPD (política, direitos do titular), piloto de 30–60 dias.
- **Gate G7 (Comercialização):** pentest/revisão de segurança, restauração de backup comprovada, monitoramento e alertas ativos, contrato/termos, suporte definido.

## 4. Trilhas paralelas (calendário externo)

| Trilha | Inicia | Bloqueia |
|---|---|---|
| Homologação adquirente/TEF | Fase 0 | Fase 3 (cartão real), Fase 4 (SmartPOS) |
| Contrato/homologação fiscal + certificado A1 | Fase 0 | Fase 3 (NFC-e) |
| Piloto: levantamento de processos e modelos 3D | Fase 0 | Fase 2 (aderência), Fase 6 (AR) |
| Jurídico/LGPD | Fase 0 | Fase 5 (dados de clientes finais) |
| Hardware de teste (SmartPOS, impressora, tablet, totem) | Fase 1 | Fase 4 |

## 5. Riscos do roadmap

| Risco | Impacto | Mitigação |
|---|---|---|
| Homologação demora meses | Cartão real atrasa | Iniciar na Fase 0; Pix e dinheiro entregam valor antes; TEF como atalho |
| Fiscal varia por UF | Retrabalho | Provedor especializado; piloto em uma UF |
| Escopo vs. equipe | Entrega parcial de tudo | Corte de piloto; classificação de status honesta |
| Offline + pagamento/fiscal | Expectativa errada | Matriz explícita do que funciona offline (ver `ARQUITETURA.md` §11) |
| Modelos 3D pesados/incompatíveis | AR lenta em celular fraco | Orçamento de tamanho, otimização, fallback, teste em aparelhos reais |
| Hardware modesto | Travamentos (queixa do concorrente segundo o Markdown) | Kotlin nativo, PWA leve, testes em aparelho de entrada |
