#!/usr/bin/env sh
# Gera segredos fortes e cria o .env a partir do .env.example (nao sobrescreve um .env existente).
set -eu
cd "$(dirname "$0")/.."
if [ -f .env ]; then echo ".env ja existe; nada foi alterado." >&2; exit 1; fi
command -v openssl >/dev/null || { echo "openssl e necessario" >&2; exit 1; }
DB_PASS=$(openssl rand -hex 24)
JWT=$(openssl rand -base64 48 | tr -d '\n')
sed -e "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=${DB_PASS}|" \
    -e "s|^DB_PASSWORD=.*|DB_PASSWORD=${DB_PASS}|" \
    -e "s|^APP_JWT_SECRET=.*|APP_JWT_SECRET=${JWT}|" \
    .env.example > .env
chmod 600 .env
echo ".env criado com segredos novos. Defina APP_BOOTSTRAP_ADMIN_EMAIL/PASSWORD para o primeiro acesso."
