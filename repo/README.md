# Plataforma de PDV e gestão para alimentação (nome provisório: LEV)

Monorepo: backend Java/Spring Boot, frontend Next.js, contrato OpenAPI.

```
apps/api        Backend (Java 17, Spring Boot, PostgreSQL, Flyway)
apps/admin      Back-office web (Next.js, React, Tailwind, shadcn/ui)
packages/api    Contrato OpenAPI (fonte única) + tipos TypeScript gerados
packages/config Marca/identidade centralizadas
docs/           Auditoria, arquitetura, roadmap, backlog, modelo de dados, integrações, permissões, decisões
```

## Comece por aqui
1. `docs/FASE0_RELATORIO.md` — o que foi feito, o que foi verificado e o que **não** foi.
2. `docs/ROTACAO_DE_SEGREDOS.md` — ação obrigatória sobre as credenciais do projeto antigo.
3. Execução: `./scripts/gen-secrets.sh` e `docker compose up --build`.

## Estado
Fase 0 (fundação) implementada. **Gate de segurança G0 ainda não aprovado:** falta rodar `./mvnw verify` (ver relatório).
