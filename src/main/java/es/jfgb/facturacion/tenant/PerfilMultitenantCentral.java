package es.jfgb.facturacion.tenant;

/**
 * Detecta el arranque del backend central antes de que
 * BackendApplication prepare la configuracion MySQL desktop.
 *
 * El backend central recibe su datasource de forma externa y
 * nunca debe reutilizar application.properties del desktop.
 */
public final class PerfilMultitenantCentral {

    public static final String PERFIL =
            "multitenant-central";

    private static final String PROPIEDAD =
            "spring.profiles.active";

    private static final String VARIABLE_ENTORNO =
            "SPRING_PROFILES_ACTIVE";

    private static final String ARGUMENTO =
            "--spring.profiles.active=";

    private PerfilMultitenantCentral() {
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

    /*
     * Deliberadamente package-private.
     * No forma parte de la API pública.
     */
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