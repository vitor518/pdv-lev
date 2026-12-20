# Fase 0 — Relatório de Execução

Data: 13/11/2026. Escopo: BACKLOG F-01…F-17 (fundação e segurança).

## 1. Resumo honesto

A fundação foi **escrita por inteiro**, mas o **backend Java nunca foi compilado nem teve seus testes executados** nesta sessão: o ambiente de trabalho não tem Maven nem acesso ao Maven Central. Por isso o **Gate G0 (Segurança) NÃO está aprovado**. Ele só será aprovado quando o CI (`./mvnw verify`) rodar verde na sua máquina ou no GitHub Actions.

O que foi **de fato executado e comprovado** aqui está na tabela abaixo. O resto é "escrito, não verificado" e está marcado assim.

| Item | Evidência | Situação |
|---|---|---|
| Migration `V1__fundacao.sql` | Aplicada em PostgreSQL 16 real, sem erro | **Verificado** |
| Isolamento entre tenants no banco | FK composta (tenant_id, id): produto do tenant B apontando para categoria do tenant A é recusado | **Verificado** |
| Trilha de auditoria imutável | UPDATE e DELETE em `auditoria_evento` recusados por trigger | **Verificado** |
| Constraints (estoque ≥ 0, qtd > 0, e-mail minúsculo, CPF único por tenant com soft delete, `operation_id` único) | 10 cenários executados, todos como projetado | **Verificado** |
| Baixa de estoque atômica | 40 compradores simultâneos para 10 unidades → **exatamente 10 vendas**. O padrão do código legado (ler→checar→gravar) aceitou **40** | **Verificado (SQL exato do repositório)** |
| Bloqueio de login (5 falhas) | SQL do repositório executado: 4 falhas não bloqueiam; a 5ª bloqueia e zera o contador | **Verificado (SQL)** |
| Lógica pura (UUIDv7, CPF/CNPJ incl. CNPJ alfanumérico, limitador de taxa, hash SHA-256, matriz de permissões) | 31 verificações executadas com `java` | **Verificado** |
| Sintaxe de todo o Java (main + test) | `javac` sem erros de sintaxe (só erros de resolução, por faltarem os jars) | **Verificado parcialmente** |
| Frontend: `tsc` | 0 erros, incluindo a checagem de contrato contra o OpenAPI | **Verificado** |
| Frontend: `next build` | Passa, sem acesso à internet (fonte local) | **Verificado** |
| Frontend: `pnpm audit --prod` | 0 vulnerabilidades (antes: 95; 4 críticas, 42 altas) | **Verificado** |
| Compilação do backend, Flyway/Hibernate `validate`, Spring Security, testes JUnit/Testcontainers | Escritos (30 testes, ≈770 linhas) | **NÃO executado** |
| `docker compose up`, Dockerfiles, workflow do GitHub Actions | Escritos | **NÃO executado** |

## 2. Status por item do backlog

| ID | Item | Status |
|---|---|---|
| F-01 | Fechar cadastro público; sem `role` vindo do cliente | **Implementado** (não existe mais `/register`; usuários só por quem tem `usuario:gerir`, sem escalada de privilégio). Teste escrito, não executado |
| F-02 | Remover segredos; rotacionar | **Parcial.** O código novo não contém segredo algum e a aplicação **não sobe** sem `APP_JWT_SECRET` forte. **Rotacionar e limpar o histórico git é ação sua** (ver `ROTACAO_DE_SEGREDOS.md`) |
| F-03 | Build reproduzível e CI | **Implementado, não executado** (wrapper `.mvn` recriado; workflow com build, testes, auditoria e varredura de segredos) |
| F-04 | Docker/compose | **Parcial.** Postgres + API + admin. Redis e MinIO **não** incluídos: nada os usa ainda (ADR-002/013) |
| F-05 | Atualizar dependências | **Parcial.** Spring Boot 3.5.6 (ver §5), removidos H2, devtools, iText 5, spring-mail, Lombok, MapStruct, Caelum Stella. Não compilado |
| F-06 | Flyway, UUID v7, tenant | **Implementado e verificado no PostgreSQL**; mapeamento JPA (`ddl-auto=validate`) ainda não verificado |
| F-07 | Multi-tenant | **Implementado.** Tenant sempre do JWT; repositórios estendem `Repository` (não existe `findById/findAll/deleteById` sem tenant: o código nem compila se alguém tentar); FKs compostas no banco. **RLS do PostgreSQL NÃO implementada** (ver §4). Teste de isolamento escrito, não executado |
| F-08 | IAM | **Implementado:** access JWT de 10 min, refresh opaco com rotação e detecção de reuso (revoga a família), logout, logout-all, bloqueio por conta, troca de senha que encerra sessões. Não executado |
| F-09 | RBAC aplicado | **Implementado** (`@PreAuthorize` em todo endpoint de negócio; 11 papéis padrão por tenant; matriz verificada em lógica pura). Células "com limite/aprovação" da matriz **não** concedidas (Fase 1) |
| F-10 | Brute force, CORS, headers | **Parcial.** Bloqueio por conta (SQL verificado), limite por IP **em memória (1 instância)**, CORS por configuração sem `*`, headers de segurança, Swagger só em dev. Rate limit distribuído (Redis) fica para quando houver 2+ instâncias |
| F-11 | Erros padronizados | **Implementado** (RFC 7807; validação → 400; credencial → 401; sem vazamento de mensagem interna). Não executado |
| F-12 | Auditoria e logs | **Implementado** (eventos transacionais e imutáveis; logs JSON ECS em `prod` com `requestId/tenantId/userId`). Auditoria verificada no banco |
| F-13 | Observabilidade | **Parcial.** Actuator + Prometheus na porta 8081 (não publicada). **Sentry não** incluído (exige conta/DSN) |
| F-14 | Contrato OpenAPI | **Implementado** (`packages/api/openapi.yaml`, 33 operações; tipos gerados; `tsc` falha se o frontend divergir; teste `OpenApiContractIT` compara com o backend; **não executado**). Na prática a checagem já achou um erro real: campos `null` |
| F-15 | Frontend seguro | **Implementado em parte.** Sem `localStorage`; access token só em memória; refresh em cookie HttpOnly; telemetria de terceiros removida; fonte local; `ignoreBuildErrors` removido; 95→0 vulnerabilidades. **Sem middleware de rota/BFF**: a proteção das páginas ainda é no cliente (a proteção real dos dados é a API) |
| F-16 | Marca centralizada | **Implementado** (`packages/config/src/brand.ts` e `APP_PRODUCT_NAME`; pacote Java neutro `app.plataforma`) |
| F-17 | Monorepo | **Parcial.** `apps/admin`, `packages/config`, `packages/api`. `apps/menu` e `apps/totem` **não** foram criados (seriam pastas vazias; nascem nas Fases 3/5) |

## 3. O que mudou no legado (e por quê)

Funcionalidades preservadas (reconstruídas sobre o novo modelo): login, categorias, produtos, clientes, vendas, dashboard, exportação Excel, perfil. Mudanças de comportamento intencionais:

- **Venda:** quantidade ≤ 0 e itens vazios agora são recusados (o legado permitia quantidade negativa, que **aumentava o estoque**); preço sempre do servidor; baixa atômica; `operationId` idempotente; cancelamento com motivo que devolve o estoque (antes não existia).
- **Estoque do produto:** o formulário de edição não sobrescreve mais o saldo; há "ajuste de estoque" com motivo e auditoria. Substituído por ledger na Fase 1 (E-02).
- **Pagamento:** o campo é `meioPagamentoInformado`, um **registro manual**. Nenhum pagamento é processado nem simulado.
- **Dashboard:** removido o "Lucro Mensal" (o sistema não tem custo; o número era inventado) e o card "Vendas Hoje" que mostrava uma contagem formatada como dinheiro. Agora: faturamento hoje/mês (vendas finalizadas), produtos ativos, alertas de reposição.
- **Clientes:** removida a coluna "Total Compras" (sempre 0); CPF/CNPJ mascarado para quem só pode ler; busca no servidor.
- **Troca de senha:** era um `setTimeout` que fingia sucesso; agora é real e encerra as sessões.
- **Exclusões:** produto, categoria e cliente são excluídos logicamente (preservam o histórico de vendas).

## 4. Desvios do planejamento (e justificativa)

1. **RLS do PostgreSQL adiada.** Habilitá-la exige definir `app.tenant_id` por transação e não consegui testar isso aqui; uma RLS não verificada pode derrubar a aplicação inteira. A proteção atual: tenant do JWT + repositórios sem métodos inseguros + FKs compostas. RLS entra na Fase 1 com teste (BACKLOG F-07b).
2. **E-mail único na plataforma** (ADR-014), em vez de por tenant: o login não pede a empresa. Mudar depois exige informar a empresa no login.
3. **Sem Lombok e sem MapStruct** (ADR-015): menos magia de compilação, e acaba o risco de recursão em `toString/hashCode` nas entidades.
4. **Refresh em cookie HttpOnly + access token em memória**, sem BFF (ADR-016): protege contra roubo de token por XSS sem exigir um servidor intermediário agora.
5. **CPF/CNPJ ainda sem criptografia** em repouso (LGPD): C-05 (Fase 1). Mascarado na leitura.
6. **Sem Redis/MinIO/Sentry** nesta fase: não têm uso ainda.

## 5. Riscos conhecidos ao rodar pela primeira vez

Como o backend não foi compilado, espere uma rodada de ajustes. Os pontos de maior risco, em ordem:

1. **Versão do Spring Boot.** Usei 3.5.6 porque conheço bem as APIs; **não é a linha mais nova** (confira em start.spring.io). A migração para 4.x é tarefa à parte (F-05b).
2. **Validação do mapeamento JPA** (`ddl-auto=validate`) contra o esquema: nomes de coluna/tipos.
3. **Consultas nativas** com parâmetros `Instant` e coleções (`in (:ids)`), e `@EntityGraph` com `@ElementCollection`.
4. **Placeholder `${app.swagger.enabled}`** em `springdoc.*` (application.yml).
5. **Testcontainers** exige Docker acessível.
6. O `mvnw` foi mantido do projeto original, com `maven-wrapper.properties` recriado (Maven 3.9.9).

Como diagnosticar: `cd apps/api && ./mvnw -B verify`. Cole aqui a saída de qualquer falha e eu corrijo.

## 6. Como executar

```bash
./scripts/gen-secrets.sh                 # cria .env com segredos novos
# edite .env: APP_BOOTSTRAP_ADMIN_EMAIL e APP_BOOTSTRAP_ADMIN_PASSWORD (min. 10 caracteres)
docker compose up --build                # banco + api + admin
# admin: http://localhost:3000   api: http://localhost:8080   (Swagger apenas com SPRING_PROFILES_ACTIVE=dev)
# depois do primeiro start, REMOVA APP_BOOTSTRAP_ADMIN_PASSWORD do .env
```

Desenvolvimento sem Docker para a API: suba só o banco (`docker compose up db`), exporte as variáveis do `.env` e rode `cd apps/api && ./mvnw spring-boot:run`. Frontend: `pnpm install && pnpm dev:admin`.

Testes: `cd apps/api && ./mvnw verify` (precisa de Docker). Frontend: `pnpm typecheck && pnpm build:admin`.

## 7. Ações que dependem de você

1. **Rotacionar as credenciais expostas** e tratar o histórico git (`ROTACAO_DE_SEGREDOS.md`). Eu não tenho acesso ao seu banco nem ao repositório remoto.
2. Rodar `./mvnw verify` e me enviar o resultado (Gate G0).
3. Criar o repositório novo a partir deste ZIP (sem o histórico antigo).
4. Decisões pendentes de `DECISOES_TECNICAS.md` (adquirente, provedor fiscal, UF, equipe).
5. As trilhas externas (H-01…H-06) continuam abertas e sem dono.

## 8. Próximo passo

Com G0 aprovado: Fase 1 — ledger de estoque e fichas técnicas, caixa, pedido com estados e eventos imutáveis, RLS, cifra de dados pessoais, adaptador Pix em sandbox.
