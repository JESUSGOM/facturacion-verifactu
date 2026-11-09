package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.AperturaNavegadorInicio;
import es.jfgb.facturacion.security.DesktopProdHttpSecurityConfiguration;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;

/**
 * Contexto Spring exclusivo del agente local multitenant.
 *
 * El agente no accede directamente a la base de datos central.
 * Por ello este contexto excluye expresamente toda la
 * infraestructura JDBC/JPA/Flyway.
 *
 * No existe ComponentScan sobre el backend de negocio:
 * los componentes permitidos se incorporan expresamente.
 */
@Profile("multitenant-agent")
@Configuration(
        proxyBeanMethods = false
)
@EnableAutoConfiguration(
        exclude = {
                DataSourceAutoConfiguration.class,
                DataSourceTransactionManagerAutoConfiguration.class,
                JdbcTemplateAutoConfiguration.class,
                HibernateJpaAutoConfiguration.class,
                DataJpaRepositoriesAutoConfiguration.class,
                FlywayAutoConfiguration.class
        }
)
@Import({
        DesktopProdHttpSecurityConfiguration.class,
        AperturaNavegadorInicio.class,
        AgenteEstadoController.class,
        AgenteMaestrosProxyController.class,
        AgenteFacturasProxyController.class,
        AgenteDocumentosFacturaProxyController.class,
        AgenteEmisionFacturaProxyController.class,
        AgenteRegistrosFacturacionProxyController.class
})
public class MultitenantAgentApplication {

    @Bean
    ClienteBackendCentral.Transporte transporteBackendCentral() {

        return new JdkHttpTransporteBackendCentral();
    }

    @Bean
    FabricaClienteBackendCentral fabricaClienteBackendCentral(
            ClienteBackendCentral.Transporte transporte) {

        return new FabricaClienteBackendCentral(
                transporte
        );
    }

    @Bean
    EstadoInstalacionCentralService estadoInstalacionCentralService(
            FabricaClienteBackendCentral fabrica,
            tools.jackson.databind.json.JsonMapper jsonMapper) {

        return new EstadoInstalacionCentralService(
                fabrica,
                jsonMapper
        );
    }
}