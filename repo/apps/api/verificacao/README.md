# Verificações independentes (executadas na Fase 0)

Evidências que **não dependem de Maven nem de Spring**, para você repetir:

- `constraints.sql` — aplica a migration em um PostgreSQL e testa isolamento entre tenants (FK composta), auditoria imutável, unicidades e checks. Uso: crie um banco, rode `V1__fundacao.sql` e depois `psql -f constraints.sql`. Cada falha esperada aparece como `ERROR`.
- `Harness.java` — executa a lógica pura (UUIDv7, CPF/CNPJ, limitador de taxa, SHA-256, matriz de permissões). Copie junto de `UuidV7`, `Documento`, `FixedWindowRateLimiter`, `TokenHasher`, `Permissao`, `DefaultRoles` (pacotes `app.plataforma.*`), compile com `javac` e rode `java app.plataforma.common.Harness`.

Estes testes **não substituem** `./mvnw verify`.
