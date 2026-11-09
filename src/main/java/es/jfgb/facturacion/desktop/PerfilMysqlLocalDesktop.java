package es.jfgb.facturacion.desktop;

/**
 * Detecta el modo comercial con MySQL 8.4 instalado
 * localmente en el PC del cliente.
 *
 * En este modo el datasource apunta a 127.0.0.1 y no debe
 * aplicarse la confianza TLS especifica del MySQL remoto
 * de Dinahosting.
 *
 * La deteccion ocurre antes de arrancar Spring.
 */
public final class PerfilMysqlLocalDesktop {

    public static final String PERFIL =
            "mysql-local";

    private static final String PROPIEDAD =
            "spring.profiles.active";

    private static final String VARIABLE_ENTORNO =
            "SPRING_PROFILES_ACTIVE";

    private static final String ARGUMENTO =
            "--spring.profiles.active=";

    private PerfilMysqlLocalDesktop() {
    }

    public static boolean activo(
            String[] args) {

        if (
                contienePerfil(
                        System.getProperty(
                                PROPIEDAD
                        )
                )
        ) {
            return true;
        }

        if (
                contienePerfil(
                        System.getenv(
                                VARIABLE_ENTORNO
                        )
                )
        ) {
            return true;
        }

        if (args == null) {
            return false;
        }

        for (String argumento : args) {

            if (
                    argumento == null
                            || !argumento.startsWith(
                                    ARGUMENTO
                            )
            ) {
                continue;
            }

            String perfiles =
                    argumento.substring(
                            ARGUMENTO.length()
                    );

            if (
                    contienePerfil(
                            perfiles
                    )
            ) {
                return true;
            }
        }

        return false;
    }

    static boolean contienePerfil(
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
                    PERFIL.equalsIgnoreCase(
                            perfil.trim()
                    )
            ) {
                return true;
            }
        }

        return false;
    }
}