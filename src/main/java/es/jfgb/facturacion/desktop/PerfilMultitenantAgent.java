package es.jfgb.facturacion.desktop;

/**
 * Detecta el modo del futuro agente local multitenant
 * antes de que Spring Boot llegue a arrancar.
 *
 * Este detector no lee credenciales, no accede a BBDD
 * y no realiza conexiones de red.
 */
public final class PerfilMultitenantAgent {

    public static final String PERFIL =
            "multitenant-agent";

    private static final String PROPIEDAD =
            "spring.profiles.active";

    private static final String ARGUMENTO =
            "--spring.profiles.active=";

    private PerfilMultitenantAgent() {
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