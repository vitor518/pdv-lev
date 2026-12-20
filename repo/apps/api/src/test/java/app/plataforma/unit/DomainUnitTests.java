package app.plataforma.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.plataforma.common.ApiException;
import app.plataforma.common.Documento;
import app.plataforma.common.UuidV7;
import app.plataforma.iam.DefaultRoles;
import app.plataforma.iam.PasswordPolicy;
import app.plataforma.iam.Permissao;
import app.plataforma.iam.TokenHasher;
import app.plataforma.security.FixedWindowRateLimiter;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class DomainUnitTests {

    @Test
    void uuidV7TemVersaoEVarianteCorretas() {
        UUID u = UuidV7.next();
        assertThat(u.version()).isEqualTo(7);
        assertThat(u.variant()).isEqualTo(2);
        Set<UUID> set = new HashSet<>();
        for (int i = 0; i < 50_000; i++) set.add(UuidV7.next());
        assertThat(set).hasSize(50_000);
    }

    @Test
    void documentos() {
        assertThat(Documento.valido("529.982.247-25")).isTrue();
        assertThat(Documento.valido("529.982.247-24")).isFalse();
        assertThat(Documento.valido("111.111.111-11")).isFalse();
        assertThat(Documento.valido("11.222.333/0001-81")).isTrue();
        assertThat(Documento.valido("12.ABC.345/01DE-35")).isTrue(); // CNPJ alfanumerico (exemplo oficial)
        assertThat(Documento.valido("12.ABC.345/01DE-36")).isFalse();
    }

    @Test
    void politicaDeSenha() {
        assertThatThrownBy(() -> PasswordPolicy.validate("curta", "a@b.com")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("1234567890", "a@b.com")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("aaaaaaaaaaaa", "a@b.com")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("x".repeat(80) + "yz1", "a@b.com")).isInstanceOf(ApiException.class);
        PasswordPolicy.validate("Senha-Forte-123", "a@b.com");
    }

    @Test
    void rateLimiterBloqueiaELibera() {
        AtomicLong now = new AtomicLong();
        FixedWindowRateLimiter rl = new FixedWindowRateLimiter(2, 1000, now::get);
        assertThat(rl.tryAcquire("k")).isTrue();
        assertThat(rl.tryAcquire("k")).isTrue();
        assertThat(rl.tryAcquire("k")).isFalse();
        now.set(1500);
        assertThat(rl.tryAcquire("k")).isTrue();
    }

    @Test
    void hashEhDeterministicoETokenEhAleatorio() {
        assertThat(TokenHasher.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(TokenHasher.randomToken()).isNotEqualTo(TokenHasher.randomToken());
    }

    @Test
    void matrizDePermissoes() {
        var roles = DefaultRoles.all();
        assertThat(roles).hasSize(11);
        assertThat(roles.get(DefaultRoles.PROPRIETARIO)).hasSize(Permissao.values().length);
        assertThat(roles.get(DefaultRoles.CAIXA)).contains(Permissao.PEDIDO_CRIAR)
                .doesNotContain(Permissao.CATALOGO_EDITAR, Permissao.USUARIO_GERIR, Permissao.VENDA_CANCELAR_FINALIZADA);
        assertThat(roles.get(DefaultRoles.GARCOM)).doesNotContain(Permissao.PAGAMENTO_RECEBER);
        assertThat(roles.get(DefaultRoles.GERENTE)).contains(Permissao.VENDA_CANCELAR_FINALIZADA)
                .doesNotContain(Permissao.AUDITORIA_LER);
    }
}
