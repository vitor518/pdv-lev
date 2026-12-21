package app.plataforma.tenant;

import app.plataforma.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro tenant e o proprietario SOMENTE se o banco estiver vazio e as variaveis
 * APP_BOOTSTRAP_ADMIN_EMAIL / APP_BOOTSTRAP_ADMIN_PASSWORD estiverem definidas. Nao ha usuario nem senha padrao.
 * Depois do primeiro start, remova a senha do ambiente.
 */
@Component
public class BootstrapRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(BootstrapRunner.class);

    private final AppProperties props;
    private final TenantRepository tenants;
    private final TenantProvisioningService provisioning;

    public BootstrapRunner(AppProperties props, TenantRepository tenants, TenantProvisioningService provisioning) {
        this.props = props;
        this.tenants = tenants;
        this.provisioning = provisioning;
    }

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Bootstrap b = props.bootstrap();
        if (tenants.count() > 0) {
            return;
        }
        if (!b.enabled()) {
            log.warn("Banco sem tenants e bootstrap nao configurado: defina APP_BOOTSTRAP_ADMIN_EMAIL e APP_BOOTSTRAP_ADMIN_PASSWORD");
            return;
        }
        provisioning.provision(b.tenantName(), "Proprietário", b.adminEmail(), b.adminPassword());
        log.info("Tenant inicial criado. Remova APP_BOOTSTRAP_ADMIN_PASSWORD do ambiente.");
    }
}
