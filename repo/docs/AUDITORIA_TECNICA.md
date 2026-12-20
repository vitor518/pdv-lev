# Auditoria Técnica — StockPro (base do futuro LEV)

> **Documento histórico (11/11/2026):** descreve o estado do projeto ORIGINAL, antes da Fase 0. O que foi corrigido desde então está em `FASE0_RELATORIO.md`. Os achados S-01…S-14 e A-01…A-14 abaixo são do legado.

> Data: 11/11/2026 · Escopo: ZIP `StockPro-main.zip` (backend Java na raiz + `stockproFrontend-main/`) e `Markdown_colado.md` (pesquisa de mercado).
> Nenhum arquivo do projeto foi modificado. Segredos encontrados **não são reproduzidos** neste documento.

## 1. Veredito

O StockPro é um **CRUD de estoque/vendas de nível acadêmico** (pacote `br.ifsp`), com ~11 endpoints e 7 telas. Está muito longe de um PDV de alimentação, e hoje **frontend e backend não se comunicam com sucesso nem no login**. A fundação (Spring Boot + JPA + JWT + Next.js/shadcn) é aproveitável como ponto de partida, mas a modelagem de dados, a segurança e os contratos precisam ser refeitos antes de qualquer módulo novo.

Há **dois achados que impedem qualquer uso fora de um computador local**: (1) qualquer pessoa na internet pode se cadastrar como ADMIN; (2) credenciais e segredos de fallback estão em `application.properties`.

## 2. O que foi (e não foi) verificado

| Verificação | Resultado |
|---|---|
| Leitura integral do código (≈100 arquivos Java, ≈60 TS/TSX) | Feita |
| `mvn compile` / `mvn test` do backend | **Não executado.** O sandbox não tem Maven nem acesso ao Maven Central, e o `mvnw` do ZIP está quebrado (pasta `.mvn/` ausente). Compilação e testes **não confirmados** |
| `tsc --noEmit` do frontend | Passa, 0 erros (apesar de `ignoreBuildErrors: true`, o flag é desnecessário) |
| `next build` do frontend | Falhou **neste sandbox** ao baixar Geist do Google Fonts. Causa ambiental, mas revela dependência de rede no build (usar `next/font/local`) |
| `pnpm audit --prod` | 95 vulnerabilidades (4 críticas, 42 altas, 44 moderadas, 5 baixas), incl. crítica em `next` |
| Execução ponta a ponta (login → venda) | **Não executada** (sem backend rodando). Achados marcados *[leitura]* vêm da análise do código e precisam ser confirmados em runtime |
| Vídeo de AR (TikTok) | Não acessado; usada a descrição funcional do prompt |

## 3. Arquitetura encontrada

- **Backend:** Spring Boot 3.2.0, Java 17, camadas clássicas (controller → service → repository), JPA/Hibernate com `ddl-auto=update`, PostgreSQL (H2 também no classpath), MapStruct, Lombok, JWT (jjwt 0.12.3), springdoc 2.2.0, Apache POI, iText 5, spring-mail, Caelum Stella. Injeção por campo (`@Autowired`).
- **Frontend:** Next.js 16 / React 19 / Tailwind 4 / shadcn+Radix / axios / lucide / recharts. **Todas** as páginas são Client Components; token JWT em `localStorage`; sem middleware de rota.
- **Implantação:** inexistente (sem Dockerfile, compose, CI, `.gitignore`, migrations, profiles reais). `spring.profiles.active=dev` fixo.
- **Testes:** um único `contextLoads`, que depende de PostgreSQL local.
- **Domínio:** Categoria, Produto (com `qtd`), Cliente, Venda/ItemVenda, Usuario (ADMIN/GERENTE/VENDEDOR). Enums `TipoMovimentacao`, `TipoPagamento`, `StatusProduto` existem **sem uso**.

## 4. Inventário de funcionalidades

Classificação conforme o prompt master.

| Funcionalidade | Backend | Frontend | Classificação real |
|---|---|---|---|
| Login | Existe | Existe | **Quebrado** (contrato incompatível, ver §5) |
| Cadastro de usuário | Existe (**público e inseguro**) | Sem tela | Implementado, inseguro |
| Perfil / trocar senha | Perfil sim; troca de senha **não existe** | Troca de senha é `setTimeout` simulando sucesso | **Apenas visual** (falso positivo de sucesso) |
| CRUD Categorias | Existe, sem validação | Sem tela própria | Parcial |
| CRUD Produtos | Existe, sem paginação/validação | Existe | **Quebrado** (frontend espera paginação e outros nomes) |
| CRUD Clientes | Existe | Existe | **Quebrado** (campos `email/telefone/endereco` não existem no backend) |
| Venda | Cria venda e baixa estoque | Existe (nova venda, listagem, detalhes) | **Quebrado** (`quantidade`≠`qtd`, `dataVenda`≠`data` etc.) |
| Dashboard | Resumo parcial | Existe | **Quebrado** (`/dashboard/produtos-recentes` não existe; campos diferentes) |
| Relatório de vendas (Excel) | Existe, sem filtro | Sem botão | Parcial |
| Alerta de estoque baixo | Só log a cada hora | — | Parcial |
| Pagamentos, caixa, mesas, comandas, KDS, ficha técnica, fiscal, delivery, cardápio, AR, totem, offline, multiempresa, RBAC, fidelidade, financeiro | — | — | **Não implementado** |

**Concluídas e testadas: nenhuma.**

## 5. Compatibilidade de contrato API ↔ frontend

| Ponto | Frontend envia/espera | Backend faz | Efeito |
|---|---|---|---|
| Login (request) | `password` | `senha` (`@NotBlank`) | Login falha com validação *[leitura]* |
| Login (response) | `{token, user}` | `{token, usuario}` | `data.user` indefinido; sessão não persiste |
| `GET /produtos` | Página (`content`, `totalPages`…) | `List<>` simples | `response.content` indefinido → telas de produtos e venda rápida quebram |
| Produto | `quantidadeEstoque`, `status`, `descricao`, `categoriaId` | `qtd`, sem status/descrição, `categoriaNome` | Dados vazios/NaN |
| Cliente | `email`, `telefone`, `endereco` | `contato`, `cpfCnpj` | Campos perdidos |
| Venda (request) | `quantidade`, `precoUnitario`, `tipoPagamento` | `qtd`; ignora o resto | `qtd` nulo → NPE/500 *[leitura]* |
| Venda (response) | `dataVenda`, `cliente`, `tipoPagamento`, `CONCLUIDA` | `data`, `clienteNome`, sem pagamento, `FINALIZADA` | Listagem inconsistente |
| `GET /vendas?dataInicio&dataFim` | Filtra por período | Parâmetros ignorados | Filtro inexistente |
| `GET /vendas/{id}` | Usado | Não existe | 404/405 |
| `GET /dashboard/produtos-recentes` | Usado | Não existe | Dashboard sempre em erro |
| Resumo do dashboard | `vendasHoje`, `produtosEstoque`, `alertasReposicao`, `lucroMensal` | `totalVendasHoje`, `faturamentoHoje`, `produtosComEstoqueBaixo`, `totalClientes` | Cards zerados; "lucro mensal" não existe |
| Prefixo `/api/usuario` | — | `/perfil` | Sem consumo no frontend |

Causa raiz: nenhum contrato versionado. Recomendação: OpenAPI como fonte única + cliente TypeScript gerado.

## 6. Problemas identificados

### 6.1 Segurança

| ID | Sev. | Achado |
|---|---|---|
| S-01 | **Crítico** | `POST /api/auth/register` é público e aceita `role` no corpo: qualquer pessoa cria um ADMIN |
| S-02 | **Crítico** | Senha do banco em texto plano em `application.properties`; JWT secret com **valor padrão** embutido como fallback; senha padrão fraca do admin; e-mail do admin fixo. **Rotacionar tudo** e, se o repositório existir em remoto, tratar como vazado (o histórico git mantém os valores) |
| S-03 | Alto | **Nenhum RBAC aplicado.** Existe `RoleUsuario`, mas não há `hasRole`/`@PreAuthorize`: um VENDEDOR pode excluir produtos, categorias e clientes |
| S-04 | Alto | `GET /api/produtos/**` e `/api/categorias/**` são públicos; em SaaS isso exporia catálogos de todas as empresas |
| S-05 | Alto | `AuthResponseDTO` serializa a **entidade** `Usuario`, incluindo o hash da senha, que o frontend grava em `localStorage` |
| S-06 | Alto | Venda aceita `qtd` negativa: a checagem de estoque passa e a baixa vira **entrada de estoque** com total negativo (fraude). `ItemVendaDTO`, `ProdutoRequestDTO` e `CategoriaRequestDTO` não têm validação; `@Valid` ausente nesses endpoints |
| S-07 | Médio | JWT: 24 h, sem refresh, sem revogação, `subject` = e-mail (mutável via `updateProfile`, sem checar unicidade), sem claims de papel/tenant, filtro engole exceções, validação imprime em `System.err` |
| S-08 | Médio | Sem rate limit nem bloqueio por tentativas |
| S-09 | Médio | `GlobalExceptionHandler` captura `Exception` e devolve `getMessage()` + URI: vaza detalhes e converte erros de validação e credencial inválida em **500** *[leitura]* |
| S-10 | Médio | CORS fixo em `localhost:3000`, libera `TRACE`/`CONNECT` e não está ligado ao Spring Security (preflight autenticado provavelmente falha em produção) *[leitura]* |
| S-11 | Médio | Swagger/api-docs públicos; `show-sql` e log DEBUG de SQL ativos (PII em log) |
| S-12 | Médio | Token em `localStorage` (exposto a XSS); sem middleware de rota; `@vercel/analytics` envia telemetria a terceiro (LGPD) |
| S-13 | Médio | Dependências vulneráveis/desatualizadas: Next com advisory crítico, axios, zod, lodash, postcss, sharp etc.; Spring Boot 3.2.0 fora de suporte; springdoc 2.2.0 |
| S-14 | Baixo | Validadores de CPF/CNPJ existem (`@ValidCPF/@ValidCNPJ`) mas **não são aplicados**; o DTO diz que a validação "será feita no serviço", e não é |

### 6.2 Arquitetura e modelagem

| ID | Achado |
|---|---|
| A-01 | **Sem tenant/empresa/unidade.** Unicidades globais (`Categoria.nome`, `Cliente.cpfCnpj`, `Usuario.email`) impedem SaaS |
| A-02 | IDs `Long IDENTITY`: incompatíveis com geração offline. Precisam UUID (v7 preferencialmente) |
| A-03 | `Produto` mistura item de venda e insumo; `qtd` é `Integer` (sem unidade, sem fracionamento: não suporta 150 g de carne) |
| A-04 | Sem ledger de estoque. `TipoMovimentacao` não tem entidade; o saldo é sobrescrito |
| A-05 | **Sem controle de concorrência:** leitura-modificação-escrita sem `@Version` nem lock → venda duplicada/estoque negativo sob concorrência |
| A-06 | `Venda` sem pagamentos, caixa, operador, canal, desconto, acréscimo, numeração, histórico. `CANCELADA` nunca é usada; não há cancelamento nem estorno |
| A-07 | `LocalDateTime` sem fuso; para offline/multi-fuso usar `Instant`/`OffsetDateTime` |
| A-08 | `ddl-auto=update`, sem Flyway/Liquibase. Não há como evoluir esquema com segurança |
| A-09 | Lombok `@Data` em entidades JPA com associações bidirecionais (`Venda`↔`ItemVenda`): risco de recursão em `toString/hashCode` |
| A-10 | Exclusão física: apagar produto/cliente com vendas gera erro de FK (500) e destrói rastreabilidade |
| A-11 | `@Cacheable("categorias")` global (cache em memória sem chave de tenant) |
| A-12 | `allow-bean-definition-overriding=true` esconde conflitos de beans |
| A-13 | Eventos de domínio síncronos, sem outbox; listener só registra log |
| A-14 | Sem trilha de auditoria real (apenas `created_by/updated_by` como string) |

### 6.3 Desempenho

`findAll()` sem paginação em vendas, clientes e relatório Excel (carrega tudo em memória, com N+1 em itens/cliente); dashboard carrega as vendas do dia inteiras para somar em Java; `LIKE '%x%'` sem índice; relatório sem filtro de período.

### 6.4 Qualidade, dependências e documentação

- Dependências sem uso: H2, devtools em runtime, iText 5 (licença AGPL; incompatível com produto fechado sem licença comercial), spring-mail (só envia e-mail inativo). No frontend: `react-hook-form`, `zod`, `@hookform/resolvers` instalados e **não usados**; dezenas de pacotes Radix sem uso; `globals.css` duplicado e divergente (`app/` e `styles/`).
- `README.md` do backend tem uma linha; `HELP.md` cita Spring Boot 4.0.1 (inconsistente com o `pom`); `SETUP.md` cita pacote `com.stockpro` e `.env.local.example` que não existem.
- Marca "StockPro" espalhada em código, títulos, OpenAPI e e-mail (`noreply@stockpro.com`).

## 7. Riscos críticos (ordem de tratamento)

1. **S-01 e S-02:** fechar registro público; rotacionar e externalizar segredos (antes de qualquer deploy ou push remoto).
2. **S-06 e A-05:** integridade de venda/estoque (validação + lock/versão).
3. **Contratos (§5):** sistema inoperante ponta a ponta.
4. **A-01/A-02:** multi-tenant e UUID: quanto mais código sobre a modelagem atual, mais caro o retrabalho.
5. **Compilação/CI não comprovadas:** estabelecer build reproduzível (wrapper corrigido, Testcontainers).
6. **Riscos de prazo externo** (não técnicos): homologação com adquirente, contrato com provedor fiscal, certificado A1 (ver `INTEGRACOES.md`).

## 8. Preservar, refatorar, construir

**Preservar:** esqueleto Spring Security + BCrypt; MapStruct; `Specification` de produtos (evoluir); validadores CPF/CNPJ/telefone (passar a aplicar); `PageResponseDTO`; `OpenAPIConfig`; base `Auditoria`; estrutura shadcn/ui, formatadores e validadores TS; telas de login/layout como ponto de partida visual.

**Refatorar:** modelo de dados inteiro (UUID, tenant, soft delete, `Instant`, valores monetários com precisão explícita); autenticação (access+refresh, claims, revogação); tratamento de erros (handlers específicos, formato RFC 7807); DTOs com validação; injeção por construtor; configuração por perfil e segredos; frontend para arquitetura híbrida SSR/Client, cliente de API gerado, auth por cookie `HttpOnly`; remover dependências sem uso.

**Construir:** tudo que é específico de alimentação e PDV (todos os módulos 4–26 do prompt, exceto o esqueleto de autenticação, produtos, categorias, clientes e vendas, que são reconstruídos sobre o novo modelo).

## 9. Inviabilidades e conflitos entre as fontes

1. **NestJS (Markdown §4.4) × Java/Spring (prompt):** prevalece o prompt. Ver ADR-001.
2. **"Core de regras compartilhado em TypeScript" (Markdown §4.3) × backend Java + Android Kotlin:** inviável como descrito. O backend é a autoridade das regras; clientes offline implementam um subconjunto mínimo, validado por testes de contrato. Ver ADR-006.
3. **"Pagamentos simulados" na Fase 1 (Markdown §7) × "não simular pagamentos reais" (prompt):** conflito resolvido com sandbox explícito do provedor e rótulo "não é transação real". Ver `INTEGRACOES.md`.
4. **Escopo × equipe:** o Markdown fala em duas pessoas. O escopo completo do prompt (26 módulos + 3 apps nativos/kiosque + fiscal + AR) é de vários anos-pessoa. Recomendo um **corte de piloto** (ver `ROADMAP.md`) em vez de tentar "um MVP de tudo" em paralelo.
5. **Offline e TEF/fiscal:** pagamento com cartão e autorização fiscal normal **exigem conectividade** (ou modos de contingência específicos). O offline cobre registro de pedidos/vendas e dinheiro, não aprovação de cartão on-line.
