\set ON_ERROR_STOP off
\pset pager off
insert into tenant(id,nome,slug,created_at,updated_at) values
 ('00000000-0000-7000-8000-00000000000a','A','a',now(),now()),('00000000-0000-7000-8000-00000000000b','B','b',now(),now());
insert into categoria(id,tenant_id,nome,created_at,updated_at) values('00000000-0000-7000-8000-0000000000c1','00000000-0000-7000-8000-00000000000a','Lanches',now(),now());
\echo '--- 1) produto do tenant B apontando para categoria do tenant A (deve FALHAR por FK composta)'
insert into produto(id,tenant_id,categoria_id,nome,preco,estoque_qtd,status,created_at,updated_at) values
 ('00000000-0000-7000-8000-0000000000d9','00000000-0000-7000-8000-00000000000b','00000000-0000-7000-8000-0000000000c1','X',1,1,'ATIVO',now(),now());
\echo '--- 2) produto do tenant A na categoria de A (deve passar)'
insert into produto(id,tenant_id,categoria_id,nome,preco,estoque_qtd,status,created_at,updated_at) values
 ('00000000-0000-7000-8000-0000000000d1','00000000-0000-7000-8000-00000000000a','00000000-0000-7000-8000-0000000000c1','Burger',10,10,'ATIVO',now(),now());
\echo '--- 3) estoque negativo (deve FALHAR por check)'
update produto set estoque_qtd = -1 where id='00000000-0000-7000-8000-0000000000d1';
\echo '--- 4) auditoria imutavel (UPDATE e DELETE devem FALHAR)'
insert into auditoria_evento(id,acao,ocorrido_em) values('00000000-0000-7000-8000-0000000000e1','TESTE',now());
update auditoria_evento set acao='X';
delete from auditoria_evento;
\echo '--- 5) cpf duplicado no mesmo tenant (2a deve FALHAR); apos soft delete (deve passar)'
insert into cliente(id,tenant_id,nome,cpf_cnpj,created_at,updated_at) values('00000000-0000-7000-8000-0000000000f1','00000000-0000-7000-8000-00000000000a','Ana','52998224725',now(),now());
insert into cliente(id,tenant_id,nome,cpf_cnpj,created_at,updated_at) values('00000000-0000-7000-8000-0000000000f2','00000000-0000-7000-8000-00000000000a','Ana2','52998224725',now(),now());
update cliente set deleted_at=now() where id='00000000-0000-7000-8000-0000000000f1';
insert into cliente(id,tenant_id,nome,cpf_cnpj,created_at,updated_at) values('00000000-0000-7000-8000-0000000000f2','00000000-0000-7000-8000-00000000000a','Ana2','52998224725',now(),now());
\echo '--- 6) mesmo cpf em OUTRO tenant (deve passar)'
insert into cliente(id,tenant_id,nome,cpf_cnpj,created_at,updated_at) values('00000000-0000-7000-8000-0000000000f3','00000000-0000-7000-8000-00000000000b','Bia','52998224725',now(),now());
\echo '--- 7) e-mail com maiuscula (deve FALHAR)'
insert into usuario(id,tenant_id,email,nome,senha_hash,created_at,updated_at) values('00000000-0000-7000-8000-0000000000a1','00000000-0000-7000-8000-00000000000a','Foo@x.com','n','h',now(),now());
insert into usuario(id,tenant_id,email,nome,senha_hash,created_at,updated_at) values('00000000-0000-7000-8000-0000000000a1','00000000-0000-7000-8000-00000000000a','foo@x.com','n','h',now(),now());
\echo '--- 8) e-mail duplicado em outro tenant (deve FALHAR: unico na plataforma, ADR-014)'
insert into usuario(id,tenant_id,email,nome,senha_hash,created_at,updated_at) values('00000000-0000-7000-8000-0000000000a2','00000000-0000-7000-8000-00000000000b','foo@x.com','n','h',now(),now());
\echo '--- 9) item de venda com qtd negativa (deve FALHAR)'
insert into venda(id,tenant_id,data,status,total,created_at,updated_at) values('00000000-0000-7000-8000-0000000000b1','00000000-0000-7000-8000-00000000000a',now(),'FINALIZADA',0,now(),now());
insert into venda_item(id,tenant_id,venda_id,produto_id,nome_snapshot,qtd,preco_unit) values('00000000-0000-7000-8000-0000000000b2','00000000-0000-7000-8000-00000000000a','00000000-0000-7000-8000-0000000000b1','00000000-0000-7000-8000-0000000000d1','Burger',-5,10);
\echo '--- 10) mesma operation_id no mesmo tenant (2a deve FALHAR: idempotencia)'
update venda set operation_id='00000000-0000-7000-8000-0000000000aa' where id='00000000-0000-7000-8000-0000000000b1';
insert into venda(id,tenant_id,data,status,total,operation_id,created_at,updated_at) values('00000000-0000-7000-8000-0000000000b3','00000000-0000-7000-8000-00000000000a',now(),'FINALIZADA',0,'00000000-0000-7000-8000-0000000000aa',now(),now());
\echo '--- 11) lockout: 4 falhas nao bloqueiam; a 5a bloqueia e zera contador'
insert into usuario(id,tenant_id,email,nome,senha_hash,created_at,updated_at) values('00000000-0000-7000-8000-0000000000a3','00000000-0000-7000-8000-00000000000a','lock@x.com','n','h',now(),now());
