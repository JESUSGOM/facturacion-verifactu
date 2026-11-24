package es.jfgb.facturacion;

import es.jfgb.aprovisionamiento.AprovisionamientoInstalacionCli;
import es.jfgb.facturacion.agent.MultitenantAgentApplication;
import es.jfgb.facturacion.desktop.AprovisionarMysqlLocalCli;
import es.jfgb.facturacion.desktop.BackupMysqlLocalCli;
import es.jfgb.facturacion.desktop.BootstrapMysqlLocalDesktop;
import es.jfgb.facturacion.desktop.ConfiguracionInicialDesktop;
import es.jfgb.facturacion.desktop.InstanciaUnicaDesktop;
import es.jfgb.facturacion.desktop.ConfiguracionMysqlLocalDesktop;
import es.jfgb.facturacion.desktop.ConfianzaMysqlDesktop;
import es.jfgb.facturacion.desktop.CredencialesDesktop;
import es.jfgb.facturacion.desktop.PerfilMultitenantAgent;
import es.jfgb.facturacion.desktop.PerfilMysqlLocalDesktop;
import es.jfgb.facturacion.tenant.PerfilMultitenantCentral;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendApplication {

    public static void main(String[] args)
            throws Exception {

        if (
                BackupMysqlLocalCli
                        .solicitado(
                                args
                        )
        ) {

            BackupMysqlLocalCli
                    .ejecutar(
                            args
                    );

            return;
        }

        if (
                AprovisionarMysqlLocalCli
                        .solicitado(
                                args
                        )
        ) {

            AprovisionarMysqlLocalCli
                    .ejecutar();

            return;
        }

        /*
         * Comando administrativo explicito.
         *
         * Se resuelve antes del flujo desktop y antes
         * de seleccionar el contexto Spring normal.
         */
        if (
                AprovisionamientoInstalacionCli
                        .solicitado(
                                args
                        )
        ) {

            AprovisionamientoInstalacionCli
                    .ejecutar(
                            args
                    );

            return;
        }

        Class<?> fuenteSpring =
                fuenteSpring(
                        args
                );

        /*
         * El agente local utiliza deliberadamente un contexto
         * Spring independiente.
         *
         * Debe salir por esta rama antes de cualquier preparacion
         * de MySQL del desktop legado.
         */
        if (
                MultitenantAgentApplication.class.equals(
                        fuenteSpring
                )
        ) {

            SpringApplication.run(
                    fuenteSpring,
                    args
            );

            return;
        }

        /*
         * Flujo desktop existente.
         *
         * Se conserva intacta la preparacion de configuracion,
         * confianza TLS MySQL y credenciales locales.
         */
        if (
                requierePreparacionDesktop(
                        args
                )
        ) {

            BootstrapMysqlLocalDesktop.prepararSiNecesario(
                    args
            );

            /*
         * El ejecutable jpackage crea un proceso launcher y otro
         * proceso JVM. Eso es normal.
         *
         * Lo que debe impedirse es que un segundo doble clic
         * cree otra JVM Spring intentando ocupar otra vez 8081.
         */
        if (
                !InstanciaUnicaDesktop
                        .adquirirSiNecesario(
                                args
                        )
        ) {
            return;
        }
        ConfiguracionInicialDesktop.prepararSiNecesario(
                    args
            );

            if (
                    requiereConfianzaMysqlRemoto(
                            args
                    )
            ) {

                ConfianzaMysqlDesktop.prepararSiNecesario(
                        args
                );
            }

            CredencialesDesktop.prepararSiNecesario(
                    args
            );

            ConfiguracionMysqlLocalDesktop.prepararSiNecesario(
                    args
            );
        }

        SpringApplication.run(
                fuenteSpring,
                args
        );
    }

    static boolean requiereConfianzaMysqlRemoto(
            String[] args) {

        return !
                PerfilMysqlLocalDesktop
                        .activo(
                                args
                        );
    }

    static boolean requierePreparacionDesktop(
            String[] args) {

        return !
                PerfilMultitenantAgent
                        .activo(
                                args
                        )
                && !
                PerfilMultitenantCentral
                        .activo(
                                args
                        )
                && !
                perfilAeatPreActivo(
                        args
                );
    }

    static boolean perfilAeatPreActivo(
            String[] args) {

        if (
                contienePerfilAeatPre(
                        System.getProperty(
                                "spring.profiles.active"
                        )
                )
        ) {
            return true;
        }

        if (
                contienePerfilAeatPre(
                        System.getenv(
                                "SPRING_PROFILES_ACTIVE"
                        )
                )
        ) {
            return true;
        }

        if (args != null) {

            for (String argumento : args) {

                if (
                        argumento != null
                                && argumento.startsWith(
                                        "--spring.profiles.active="
                                )
                                && contienePerfilAeatPre(
                                        argumento.substring(
                                                "--spring.profiles.active="
                                                        .length()
                                        )
                                )
                ) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean contienePerfilAeatPre(
            String perfiles) {

        if (
                perfiles == null
                        || perfiles.isBlank()
        ) {
            return false;
        }

        for (
                String perfil :
                perfiles.split(",")
        ) {

            if (
                    "aeat-pre".equalsIgnoreCase(
                            perfil.trim()
                    )
            ) {
                return true;
            }
        }

        return false;
    }

    static Class<?> fuenteSpring(
            String[] args) {

        if (
                PerfilMultitenantAgent.activo(
                        args
                )
        ) {

            return MultitenantAgentApplication.class;
        }

        return BackendApplication.class;
    }
}