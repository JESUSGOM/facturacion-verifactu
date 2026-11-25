package es.jfgb.facturacion.desktop;

/**
 * Detecta perfiles que realizan comunicaciones reales
 * contra AEAT PRE o AEAT PRODUCCION.
 */
public final class PerfilAeatDesktop {

    private static final String PROPIEDAD =
            "spring.profiles.active";

    private static final String VARIABLE_ENTORNO =
            "SPRING_PROFILES_ACTIVE";

    private static final String ARGUMENTO =
            "--spring.profiles.active=";

    private PerfilAeatDesktop() {
    }

    public static boolean activo(
            String[] args) {

        if (
                contienePerfilAeat(
                        System.getProperty(
                                PROPIEDAD
                        )
                )
        ) {
            return true;
        }

        if (
                contienePerfilAeat(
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
                    argumento != null
                            && argumento.startsWith(
                                    ARGUMENTO
                            )
                            && contienePerfilAeat(
                                    argumento.substring(
                                            ARGUMENTO.length()
                                    )
                            )
            ) {
                return true;
            }
        }

        return false;
    }

    static boolean contienePerfilAeat(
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

            String normalizado =
                    perfil.trim();

            if (
                    "aeat-pre".equalsIgnoreCase(
                            normalizado
                    )
                            ||
                    "aeat-prod".equalsIgnoreCase(
                            normalizado
                    )
            ) {
                return true;
            }
        }

        return false;
    }
}