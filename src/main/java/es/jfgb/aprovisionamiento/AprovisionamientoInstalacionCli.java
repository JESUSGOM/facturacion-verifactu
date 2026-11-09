package es.jfgb.aprovisionamiento;

import es.jfgb.facturacion.tenant.InstalacionRepository;
import es.jfgb.facturacion.tenant.InstalacionService;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.MapPropertySource;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Comando administrativo para aprovisionar una instalacion.
 *
 * Esta clase reside deliberadamente fuera de
 * es.jfgb.facturacion para que BackendApplication no pueda
 * descubrirla mediante su component scan normal.
 *
 * El comando no abre servidor HTTP y no carga los
 * controladores ni servicios funcionales de la aplicacion.
 *
 * Flyway permanece bloqueado. El esquema central debe estar
 * previamente preparado antes de una futura ejecucion real.
 */
public final class AprovisionamientoInstalacionCli {

    public static final String ARGUMENTO =
            "--gombeth.provisionar-instalacion=true";

    private static final String PROPIEDADES_SEGURIDAD =
            "gombeth-aprovisionamiento-seguridad";

    private AprovisionamientoInstalacionCli() {
    }

    public static boolean solicitado(
            String[] args) {

        if (args == null) {
            return false;
        }

        for (String argumento : args) {

            if (
                    argumento != null
                            && ARGUMENTO.equalsIgnoreCase(
                                    argumento.trim()
                            )
            ) {
                return true;
            }
        }

        return false;
    }

    public static void ejecutar(
            String[] args) {

        SpringApplication aplicacion =
                crearAplicacion();

        try (
                ConfigurableApplicationContext contexto =
                        aplicacion.run(args)
        ) {

            InstalacionService servicio =
                    contexto.getBean(
                            InstalacionService.class
                    );

            InstalacionService
                    .CredencialesInstalacion credenciales =
                    servicio.provisionar();

            System.out.println(
                    "============================================================"
            );
            System.out.println(
                    " INSTALACION APROVISIONADA"
            );
            System.out.println(
                    "============================================================"
            );
            System.out.println(
                    "installation.id="
                            + credenciales.uuid()
            );
            System.out.println(
                    "installation.token="
                            + credenciales.token()
            );
            System.out.println(
                    "============================================================"
            );
        }
    }

    static SpringApplication crearAplicacion() {

        SpringApplication aplicacion =
                new SpringApplication(
                        Configuracion.class
                );

        aplicacion.setWebApplicationType(
                WebApplicationType.NONE
        );

        /*
         * Estas propiedades se insertan con maxima prioridad
         * antes de cargar la configuracion Spring.
         *
         * Ni argumentos, ni variables de entorno, ni ficheros
         * externos deben poder activar migraciones o AEAT
         * durante este comando administrativo.
         */
        aplicacion.addInitializers(
                contexto ->
                        contexto
                                .getEnvironment()
                                .getPropertySources()
                                .addFirst(
                                        new MapPropertySource(
                                                PROPIEDADES_SEGURIDAD,
                                                propiedadesSeguras()
                                        )
                                )
        );

        return aplicacion;
    }

    static Map<String, Object> propiedadesSeguras() {

        Map<String, Object> propiedades =
                new LinkedHashMap<>();

        propiedades.put(
                "spring.flyway.enabled",
                "false"
        );

        propiedades.put(
                "spring.flyway.clean-disabled",
                "true"
        );

        propiedades.put(
                "spring.jpa.hibernate.ddl-auto",
                "validate"
        );

        propiedades.put(
                "spring.main.web-application-type",
                "none"
        );

        propiedades.put(
                "verifactu.envio-habilitado",
                "false"
        );

        propiedades.put(
                "verifactu.consulta-habilitada",
                "false"
        );

        return Map.copyOf(
                propiedades
        );
    }

    /**
     * Contexto Spring minimo.
     *
     * EntityScan examina entidades JPA, no componentes Spring.
     *
     * EnableJpaRepositories queda limitado al paquete del
     * repositorio de instalaciones.
     */
    @Configuration(
            proxyBeanMethods = false
    )
    @EnableAutoConfiguration
    @EntityScan(
            basePackages = {
                    "es.jfgb.facturacion"
            }
    )
    @EnableJpaRepositories(
            basePackageClasses = {
                    InstalacionRepository.class
            }
    )
    @Import(
            InstalacionService.class
    )
    static class Configuracion {
    }
}