-- Fase 0: fundacao multi-tenant, IAM, auditoria e nucleo legado migrado (categoria, produto, cliente, venda).
-- Convencoes: PK uuid (v7 gerado pela aplicacao), tenant_id em toda tabela de negocio, FKs compostas
-- (tenant_id, id) para impedir referencias entre tenants, timestamps em timestamptz (UTC).

create table tenant (
    id          uuid primary key,
    nome        varchar(150) not null,
    slug        varchar(80)  not null unique,
    status      varchar(20)  not null default 'ATIVO',
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null,
    created_by  uuid,
    updated_by  uuid,
    version     bigint       not null default 0
);

create table empresa (
    id            uuid primary key,
    tenant_id     uuid         not null references tenant (id),
    razao_social  varchar(200) not null,
    cnpj          varchar(14),
    created_at    timestamptz  not null,
    updated_at    timestamptz  not null,
    created_by    uuid,
    updated_by    uuid,
    version       bigint       not null default 0
);
create index idx_empresa_tenant on empresa (tenant_id);

create table unidade (
    id            uuid primary key,
    tenant_id     uuid         not null references tenant (id),
    empresa_id    uuid         not null references empresa (id),
    nome          varchar(150) not null,
    fuso_horario  varchar(60)  not null,
    ativa         boolean      not null default true,
    created_at    timestamptz  not null,
    updated_at    timestamptz  not null,
    created_by    uuid,
    updated_by    uuid,
    version       bigint       not null default 0
);
create index idx_unidade_tenant on unidade (tenant_id);

create table usuario (
    id               uuid primary key,
    tenant_id        uuid         not null references tenant (id),
    email            varchar(254) not null,
    nome             varchar(150) not null,
    senha_hash       varchar(100) not null,
    ativo            boolean      not null default true,
    failed_attempts  integer      not null default 0,
    locked_until     timestamptz,
    last_login_at    timestamptz,
    created_at       timestamptz  not null,
    updated_at       timestamptz  not null,
    created_by       uuid,
    updated_by       uuid,
    version          bigint       not null default 0,
    constraint ck_usuario_email_lower check (email = lower(email))
);
-- Decisao da Fase 0 (ADR-014): e-mail unico na plataforma (login sem informar a empresa).
create unique index uq_usuario_email on usuario (email);
create index idx_usuario_tenant on usuario (tenant_id);

create table papel (
    id          uuid primary key,
    tenant_id   uuid        not null references tenant (id),
    nome        varchar(60) not null,
    sistema     boolean     not null default false,
    created_at  timestamptz not null,
    updated_at  timestamptz not null,
    created_by  uuid,
    updated_by  uuid,
    version     bigint      not null default 0
);
create unique index uq_papel_nome on papel (tenant_id, lower(nome));

create table papel_permissao (
    papel_id   uuid        not null references papel (id) on delete cascade,
    permissao  varchar(80) not null,
    primary key (papel_id, permissao)
);

create table usuario_papel (
    usuario_id  uuid not null references usuario (id) on delete cascade,
    papel_id    uuid not null references papel (id),
    primary key (usuario_id, papel_id)
);

create table sessao_refresh (
    id           uuid primary key,
    usuario_id   uuid        not null references usuario (id) on delete cascade,
    tenant_id    uuid        not null references tenant (id),
    familia_id   uuid        not null,
    token_hash   varchar(64) not null,
    criado_em    timestamptz not null,
    expira_em    timestamptz not null,
    usado_em     timestamptz,
    revogado_em  timestamptz,
    ip           varchar(64),
    user_agent   varchar(300)
);
create unique index uq_sessao_token on sessao_refresh (token_hash);
create index idx_sessao_familia on sessao_refresh (familia_id);
create index idx_sessao_usuario on sessao_refresh (usuario_id);
create index idx_sessao_expira on sessao_refresh (expira_em);

create table auditoria_evento (
    id           uuid primary key,
    tenant_id    uuid,
    ator_id      uuid,
    acao         varchar(60) not null,
    entidade     varchar(60),
    entidade_id  varchar(64),
    detalhes     text,
    ip           varchar(64),
    request_id   varchar(64),
    ocorrido_em  timestamptz not null
);
create index idx_auditoria_tenant_data on auditoria_evento (tenant_id, ocorrido_em desc);

create function auditoria_imutavel() returns trigger language plpgsql as $$
begin
    raise exception 'auditoria_evento e append-only';
end;
$$;
create trigger trg_auditoria_imutavel
    before update or delete on auditoria_evento
    for each row execute function auditoria_imutavel();

create table categoria (
    id          uuid primary key,
    tenant_id   uuid         not null references tenant (id),
    nome        varchar(100) not null,
    descricao   varchar(500),
    icone       varchar(50),
    deleted_at  timestamptz,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null,
    created_by  uuid,
    updated_by  uuid,
    version     bigint       not null default 0,
    constraint uq_categoria_tenant_id unique (tenant_id, id)
);
create unique index uq_categoria_nome on categoria (tenant_id, lower(nome)) where deleted_at is null;

create table produto (
    id           uuid primary key,
    tenant_id    uuid          not null references tenant (id),
    categoria_id uuid          not null,
    nome         varchar(150)  not null,
    descricao    varchar(1000),
    preco        numeric(14,2) not null check (preco >= 0),
    estoque_qtd  integer       not null check (estoque_qtd >= 0),
    status       varchar(20)   not null,
    deleted_at   timestamptz,
    created_at   timestamptz   not null,
    updated_at   timestamptz   not null,
    created_by   uuid,
    updated_by   uuid,
    version      bigint        not null default 0,
    constraint uq_produto_tenant_id unique (tenant_id, id),
    constraint fk_produto_categoria foreign key (tenant_id, categoria_id) references categoria (tenant_id, id)
);
create index idx_produto_tenant_nome on produto (tenant_id, lower(nome));
create index idx_produto_tenant_categoria on produto (tenant_id, categoria_id);

create table cliente (
    id          uuid primary key,
    tenant_id   uuid         not null references tenant (id),
    nome        varchar(150) not null,
    cpf_cnpj    varchar(14),
    telefone    varchar(20),
    email       varchar(254),
    endereco    varchar(300),
    deleted_at  timestamptz,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null,
    created_by  uuid,
    updated_by  uuid,
    version     bigint       not null default 0,
    constraint uq_cliente_tenant_id unique (tenant_id, id)
);
create unique index uq_cliente_doc on cliente (tenant_id, cpf_cnpj) where cpf_cnpj is not null and deleted_at is null;
create index idx_cliente_tenant_nome on cliente (tenant_id, lower(nome));

create table venda (
    id                       uuid primary key,
    tenant_id                uuid          not null references tenant (id),
    data                     timestamptz   not null,
    status                   varchar(20)   not null,
    total                    numeric(14,2) not null check (total >= 0),
    cliente_id               uuid,
    meio_pagamento_informado varchar(30),
    operation_id             uuid,
    cancelada_em             timestamptz,
    cancelada_por            uuid,
    motivo_cancelamento      varchar(300),
    created_at               timestamptz   not null,
    updated_at               timestamptz   not null,
    created_by               uuid,
    updated_by               uuid,
    version                  bigint        not null default 0,
    constraint uq_venda_tenant_id unique (tenant_id, id),
    constraint uq_venda_operation unique (tenant_id, operation_id),
    constraint fk_venda_cliente foreign key (tenant_id, cliente_id) references cliente (tenant_id, id)
);
create index idx_venda_tenant_data on venda (tenant_id, data desc);

create table venda_item (
    id             uuid primary key,
    tenant_id      uuid          not null,
    venda_id       uuid          not null,
    produto_id     uuid          not null,
    nome_snapshot  varchar(150)  not null,
    qtd            integer       not null check (qtd > 0),
    preco_unit     numeric(14,2) not null check (preco_unit >= 0),
    constraint fk_item_venda foreign key (tenant_id, venda_id) references venda (tenant_id, id),
    constraint fk_item_produto foreign key (tenant_id, produto_id) references produto (tenant_id, id)
);
create index idx_item_venda on venda_item (venda_id);
