package app.plataforma.iam;

import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SessaoCleanupJob {
    private static final Logger log = LoggerFactory.getLogger(SessaoCleanupJob.class);

    private final SessaoRefreshRepository sessoes;
    private final Clock clock;

    public SessaoCleanupJob(SessaoRefreshRepository sessoes, Clock clock) {
        this.sessoes = sessoes;
        this.clock = clock;
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void limparExpiradas() {
        int n = sessoes.apagarExpiradasAntesDe(clock.instant().minus(Duration.ofDays(7)));
        log.info("Sessoes de refresh expiradas removidas: {}", n);
    }
}
