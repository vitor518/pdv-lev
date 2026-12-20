package app.plataforma.common;

import app.plataforma.iam.*;
import app.plataforma.security.FixedWindowRateLimiter;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class Harness {
    static int fails = 0;
    static void check(boolean ok, String name) { System.out.println((ok ? "OK    " : "FALHA ") + name); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        // UUID v7
        UUID u = UuidV7.next(1_700_000_000_000L);
        check(u.version() == 7, "UUIDv7: versao 7");
        check(u.variant() == 2, "UUIDv7: variante RFC 4122");
        check(Long.toHexString(u.getMostSignificantBits() >>> 16).equals(Long.toHexString(1_700_000_000_000L)), "UUIDv7: timestamp nos 48 bits altos");
        UUID x = UuidV7.next(1000), y = UuidV7.next(2000);
        check(x.toString().compareTo(y.toString()) < 0, "UUIDv7: ordenavel por tempo (string)");
        Set<UUID> set = new HashSet<>(); for (int i = 0; i < 100000; i++) set.add(UuidV7.next());
        check(set.size() == 100000, "UUIDv7: 100k sem colisao");

        // CPF / CNPJ
        check(Documento.valido("529.982.247-25"), "CPF valido formatado");
        check(Documento.valido("52998224725"), "CPF valido sem mascara");
        check(!Documento.valido("529.982.247-24"), "CPF DV errado rejeitado");
        check(!Documento.valido("111.111.111-11"), "CPF repetido rejeitado");
        check(Documento.valido("11.222.333/0001-81"), "CNPJ numerico valido");
        check(!Documento.valido("11.222.333/0001-82"), "CNPJ DV errado rejeitado");
        check(Documento.valido("12.ABC.345/01DE-35"), "CNPJ alfanumerico (exemplo oficial RFB) valido");
        check(!Documento.valido("12.ABC.345/01DE-36"), "CNPJ alfanumerico DV errado rejeitado");
        check(!Documento.valido("123"), "documento curto rejeitado");
        check(Documento.normalizar("  ") == null, "normalizar vazio -> null");

        // Rate limiter
        AtomicLong now = new AtomicLong(0);
        FixedWindowRateLimiter rl = new FixedWindowRateLimiter(3, 1000, now::get);
        boolean r1 = rl.tryAcquire("ip"), r2 = rl.tryAcquire("ip"), r3 = rl.tryAcquire("ip"), r4 = rl.tryAcquire("ip");
        check(r1 && r2 && r3 && !r4, "RateLimiter: 3 ok, 4a bloqueada");
        check(rl.tryAcquire("outro"), "RateLimiter: chaves independentes");
        now.set(1001);
        check(rl.tryAcquire("ip"), "RateLimiter: libera apos a janela");

        // Token hash
        check(TokenHasher.sha256Hex("abc").equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"), "SHA-256 vetor conhecido");
        String t1 = TokenHasher.randomToken(), t2 = TokenHasher.randomToken();
        check(!t1.equals(t2) && t1.length() >= 43, "Token aleatorio 256 bits, unico");

        // Matriz de permissoes
        Map<String, Set<Permissao>> roles = DefaultRoles.all();
        check(roles.size() == 11, "11 papeis padrao");
        check(roles.get(DefaultRoles.PROPRIETARIO).size() == Permissao.values().length, "Proprietario tem todas as permissoes");
        check(!roles.get(DefaultRoles.CAIXA).contains(Permissao.USUARIO_GERIR), "Caixa nao gerencia usuarios");
        check(!roles.get(DefaultRoles.CAIXA).contains(Permissao.CATALOGO_EDITAR), "Caixa nao edita catalogo (nao exclui produtos)");
        check(!roles.get(DefaultRoles.CAIXA).contains(Permissao.VENDA_CANCELAR_FINALIZADA), "Caixa nao cancela venda finalizada");
        check(roles.get(DefaultRoles.CAIXA).contains(Permissao.PEDIDO_CRIAR), "Caixa cria pedido/venda");
        check(!roles.get(DefaultRoles.GARCOM).contains(Permissao.PAGAMENTO_RECEBER), "Garcom nao recebe pagamento");
        check(roles.get(DefaultRoles.GERENTE).contains(Permissao.VENDA_CANCELAR_FINALIZADA), "Gerente cancela venda");
        check(!roles.get(DefaultRoles.GERENTE).contains(Permissao.AUDITORIA_LER), "Gerente nao le auditoria");
        check(!roles.get(DefaultRoles.CONTADOR).contains(Permissao.PEDIDO_CRIAR), "Contador nao cria pedido");
        Set<String> codes = new HashSet<>(); for (Permissao p : Permissao.values()) codes.add(p.code());
        check(codes.size() == Permissao.values().length, "Codigos de permissao unicos");
        for (var e : roles.entrySet()) { if (!DefaultRoles.allCodes().containsAll(DefaultRoles.codes(e.getValue()))) check(false, "papel com codigo desconhecido " + e.getKey()); }
        System.out.println(fails == 0 ? "\nTODOS OS TESTES PASSARAM" : "\nFALHAS: " + fails);
        System.exit(fails == 0 ? 0 : 1);
    }
}
