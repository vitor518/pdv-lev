# Rotação de Segredos e Limpeza do Histórico

O projeto original (StockPro) continha, versionados em `application.properties`: a **senha do banco de dados**, um **segredo JWT padrão** e uma **senha padrão de administrador**. Nenhum desses valores aparece nesta nova base nem em nenhum documento. Trate todos como **comprometidos**.

## 1. Banco de dados (urgente)
1. Troque a senha do usuário do banco **no provedor** (painel do serviço onde o PostgreSQL está hospedado). Se não puder trocar, crie outro usuário e desative o antigo.
2. Se o banco era acessível pela internet, restrinja o acesso por IP/rede privada.
3. Revise os logs de conexão do provedor desde a data do primeiro commit com a senha, procurando acessos desconhecidos.
4. Se o banco continha dados reais de pessoas, avalie obrigações de notificação (LGPD, art. 48) com seu jurídico.

## 2. JWT e senha de administrador
1. O segredo JWT antigo deve ser considerado inválido: quem o conhece consegue forjar tokens do sistema antigo. Esta base exige um segredo novo (`openssl rand -base64 48`) e usa tokens de 10 minutos.
2. Qualquer usuário do sistema antigo com a senha padrão deve ser desativado. O novo sistema não cria usuário padrão: o primeiro administrador nasce das variáveis `APP_BOOTSTRAP_ADMIN_*`, uma única vez.

## 3. Histórico do Git
Remover o arquivo não basta: o histórico guarda os valores.
- **Recomendado:** crie um repositório **novo** a partir do conteúdo deste ZIP (`git init` limpo). Arquive/apague o repositório antigo.
- Alternativa: reescrever o histórico com `git filter-repo` ou BFG e forçar o push; todos os clones e forks antigos continuam expostos, então rotacionar (itens 1 e 2) é obrigatório de qualquer forma.

## 4. Prevenção (já configurado)
- `.gitignore` bloqueia `.env`, `*.pem`, `*.p12`, `*.pfx`, `*.jks`, `*.key`.
- O CI executa **gitleaks** em cada push e pull request.
- A aplicação **recusa subir** sem `APP_JWT_SECRET` válido (Base64, ≥ 32 bytes).
- Ative também, no GitHub: *Secret scanning* e *Push protection*.
- Em produção, use o cofre de segredos do provedor de hospedagem em vez de arquivo `.env`.
