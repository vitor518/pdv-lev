package app.plataforma.relatorio;

import app.plataforma.audit.AuditService;
import app.plataforma.common.ApiException;
import app.plataforma.security.AuthenticatedPrincipal;
import app.plataforma.security.CurrentUser;
import app.plataforma.venda.Venda;
import app.plataforma.venda.VendaRepository;
import app.plataforma.cliente.ClienteRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RelatorioService {
    private static final int MAX_LINHAS = 50_000;
    private static final int MAX_DIAS = 366;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final VendaRepository vendas;
    private final ClienteRepository clientes;
    private final AuditService audit;
    private final ZoneId zone;

    public RelatorioService(VendaRepository vendas, ClienteRepository clientes, AuditService audit, ZoneId zone) {
        this.vendas = vendas;
        this.clientes = clientes;
        this.audit = audit;
        this.zone = zone;
    }

    /** Exporta vendas do periodo (obrigatorio, no maximo 366 dias) em paginas, limitando uso de memoria. */
    @Transactional(readOnly = true)
    public byte[] vendasXlsx(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null || fim.isBefore(inicio)) {
            throw ApiException.badRequest("periodo_invalido", "Informe dataInicio e dataFim validos");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) > MAX_DIAS) {
            throw ApiException.badRequest("periodo_muito_longo", "O periodo maximo e de 366 dias");
        }
        AuthenticatedPrincipal me = CurrentUser.require();
        Instant ini = inicio.atStartOfDay(zone).toInstant();
        Instant end = fim.plusDays(1).atStartOfDay(zone).toInstant();

        SXSSFWorkbook wb = new SXSSFWorkbook(200);
        try {
            Sheet sheet = wb.createSheet("Vendas");
            Row header = sheet.createRow(0);
            String[] cols = {"ID", "Data", "Status", "Cliente", "Meio de pagamento (informado)", "Total"};
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }
            int rowNum = 1;
            int page = 0;
            Page<Venda> result;
            do {
                result = vendas.findByTenantIdAndDataGreaterThanEqualAndDataLessThan(me.tenantId(), ini, end,
                        PageRequest.of(page++, 500, Sort.by("data").ascending().and(Sort.by("id"))));
                Map<UUID, String> nomes = nomes(me.tenantId(), result.getContent());
                for (Venda v : result.getContent()) {
                    if (rowNum > MAX_LINHAS) {
                        throw ApiException.unprocessable("relatorio_grande", "Resultado acima de 50.000 linhas: reduza o periodo");
                    }
                    Row r = sheet.createRow(rowNum++);
                    r.createCell(0).setCellValue(v.getId().toString());
                    r.createCell(1).setCellValue(FMT.format(v.getData().atZone(zone)));
                    r.createCell(2).setCellValue(v.getStatus().name());
                    r.createCell(3).setCellValue(v.getClienteId() == null ? "" : nomes.getOrDefault(v.getClienteId(), ""));
                    r.createCell(4).setCellValue(v.getMeioPagamentoInformado() == null ? "" : v.getMeioPagamentoInformado().name());
                    r.createCell(5).setCellValue(v.getTotal().doubleValue());
                }
            } while (!result.isLast());
            audit.recordCurrent("RELATORIO_EXPORTADO", "relatorio", "vendas",
                    Map.of("inicio", inicio.toString(), "fim", fim.toString(), "linhas", rowNum - 1));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao gerar planilha", e);
        } finally {
            wb.dispose();
            try {
                wb.close();
            } catch (IOException ignored) {
                // nada a fazer
            }
        }
    }

    private Map<UUID, String> nomes(UUID tenantId, List<Venda> lista) {
        List<UUID> ids = lista.stream().map(Venda::getClienteId).filter(java.util.Objects::nonNull).distinct().toList();
        Map<UUID, String> map = new HashMap<>();
        if (!ids.isEmpty()) {
            clientes.nomesPorIds(tenantId, ids).forEach(x -> map.put(x.getId(), x.getNome()));
        }
        return map;
    }
}
