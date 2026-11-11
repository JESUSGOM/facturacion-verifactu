package es.jfgb.facturacion.desktop;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Entrada administrativa para el aprovisionamiento inicial
 * del MySQL local de Gombeth Factura.
 *
 * La password root se recibe exclusivamente por variable
 * de entorno temporal. Nunca se imprime ni se persiste
 * desde esta clase.
 */
public final class AprovisionarMysqlLocalCli {

    public static final String ARGUMENTO =
            "--gombeth.mysql-local.aprovisionar";

    public static final String ENV_ROOT_PASSWORD =
            "GOMBETH_MYSQL_ROOT_PASSWORD";

    private AprovisionarMysqlLocalCli() {
    }

    public static void main(String[] args)
            throws Exception {

        ejecutar();
    }

    public static boolean solicitado(
            String[] args) {

        if (args == null) {
            return false;
        }

        for (String argumento : args) {

            if (
                    ARGUMENTO.equals(
                            argumento
                    )
            ) {
                return true;
            }
        }

        return false;
    }

    public static void ejecutar()
            throws Exception {

        String passwordAdministrador =
                System.getenv(
                        ENV_ROOT_PASSWORD
                );

        if (
                passwordAdministrador == null
                        || passwordAdministrador.isBlank()
        ) {

            throw new IllegalStateException(
                    "No esta definida la password administrativa MySQL."
            );
        }

        Path credencial =
                ConfiguracionMysqlLocalDesktop
                        .rutaPredeterminada();

        if (Files.exists(credencial)) {

            throw new IllegalStateException(
                    "La credencial MySQL local ya existe."
            );
        }

        AprovisionamientoMysqlLocalDesktop.Resultado resultado =
                AprovisionamientoMysqlLocalDesktop
                        .aprovisionarBaseDatos(
                                "root",
                                passwordAdministrador
                        );

        AprovisionamientoMysqlLocalDesktop
                .guardarCredencialUsuario(
                        credencial,
                        resultado
                );

        ConfiguracionMysqlLocalDesktop.Credencial comprobacion =
                ConfiguracionMysqlLocalDesktop
                        .cargar(
                                credencial
                        );

        if (
                !ConfiguracionMysqlLocalDesktop.USUARIO.equals(
                        comprobacion.usuario()
                )
        ) {

            throw new IllegalStateException(
                    "La credencial runtime creada no es valida."
            );
        }

        System.out.println(
                "APROVISIONAMIENTO MYSQL LOCAL: OK"
        );

        System.out.println(
                "BBDD: "
                        + ConfiguracionMysqlLocalDesktop.BASE_DATOS
        );

        System.out.println(
                "USUARIO: "
                        + ConfiguracionMysqlLocalDesktop.USUARIO
        );

        System.out.println(
                "CREDENCIAL DPAPI: OK"
        );
    }
}