package app.plataforma.dashboard;

import app.plataforma.catalogo.ProdutoRepository;
import app.plataforma.catalogo.StatusProduto;
import app.plataforma.cliente.ClienteRepository;
import app.plataforma.config.AppProperties;
import app.plataforma.security.CurrentUser;
import app.plataforma.venda.StatusVenda;
import app.plataforma.venda.VendaRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    /** Faturamento = soma das vendas FINALIZADAS (nao e saldo de caixa nem lucro; esses conceitos vem nas Fases 1 e 6). */
    public record Resumo(long vendasHoje, BigDecimal faturamentoHoje, BigDecimal faturamentoMes,
                         long produtosAtivos, long produtosEstoqueBaixo, long totalClientes) {}

    private final VendaRepository vendas;
    private final ProdutoRepository produtos;
    private final ClienteRepository clientes;
    private final AppProperties props;
    private final Clock clock;
    private final ZoneId zone;

    public DashboardService(VendaRepository vendas, ProdutoRepository produtos, ClienteRepository clientes,
                            AppProperties props, Clock clock, ZoneId zone) {
        this.vendas = vendas;
        this.produtos = produtos;
        this.clientes = clientes;
        this.props = props;
        this.clock = clock;
        this.zone = zone;
    }

    @Transactional(readOnly = true)
    public Resumo resumo() {
        UUID t = CurrentUser.tenantId();
        LocalDate hoje = LocalDate.now(clock.withZone(zone));
        Instant iniHoje = hoje.atStartOfDay(zone).toInstant();
        Instant fimHoje = hoje.plusDays(1).atStartOfDay(zone).toInstant();
        Instant iniMes = hoje.withDayOfMonth(1).atStartOfDay(zone).toInstant();
        return new Resumo(
                vendas.countByTenantIdAndStatusAndDataGreaterThanEqualAndDataLessThan(t, StatusVenda.FINALIZADA, iniHoje, fimHoje),
                nz(vendas.somaTotal(t, StatusVenda.FINALIZADA, iniHoje, fimHoje)),
                nz(vendas.somaTotal(t, StatusVenda.FINALIZADA, iniMes, fimHoje)),
                produtos.countByTenantIdAndStatus(t, StatusProduto.ATIVO),
                produtos.countByTenantIdAndStatusAndQuantidadeEstoqueLessThan(t, StatusProduto.ATIVO, props.estoque().limiteBaixo()),
                clientes.countByTenantId(t));
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
