package es.jfgb.facturacion.desktop;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class CredencialesDesktop {

    static final String CLAVE_PASSWORD =
            "spring.datasource.password";

    private CredencialesDesktop() {
    }

    public static void prepararSiNecesario(
            String[] args)
            throws IOException {

        String localAppData =
                System.getenv(
                        "LOCALAPPDATA"
                );

        if (
                localAppData == null
                        || localAppData.isBlank()
        ) {
            return;
        }

        preparar(
                ConfiguracionInicialDesktop
                        .rutaConfiguracion(
                                localAppData
                        ),
                args
        );
    }

    static void preparar(
            Path configuracion,
            String[] args)
            throws IOException {

        if (
                !Files.isRegularFile(
                        configuracion
                )
                        || Files.size(
                                configuracion
                        ) == 0L
        ) {
            return;
        }

        Properties propiedades =
                cargar(
                        configuracion
                );

        if (
                !esDesktop(
                        args,
                        propiedades
                )
        ) {
            return;
        }

        boolean configuracionModificada =
                IdentidadProductorSif.aplicar(
                        propiedades
                );

        String passwordAlmacenado =
                propiedades.getProperty(
                        CLAVE_PASSWORD
                );

        if (
                passwordAlmacenado == null
                        || passwordAlmacenado.isEmpty()
        ) {

            if (configuracionModificada) {

                ConfiguracionInicialDesktop
                        .guardarConfiguracion(
                                configuracion,
                                propiedades
                        );
            }

            return;
        }

        String passwordClaro;

        if (
                ProteccionDpapiWindows
                        .estaProtegido(
                                passwordAlmacenado
                        )
        ) {

            passwordClaro =
                    ProteccionDpapiWindows
                            .desproteger(
                                    passwordAlmacenado
                            );
        }
        else {

            passwordClaro =
                    passwordAlmacenado;

            propiedades.setProperty(
                    CLAVE_PASSWORD,
                    ProteccionDpapiWindows
                            .proteger(
                                    passwordClaro
                            )
            );

            configuracionModificada = true;
        }

        if (configuracionModificada) {

            ConfiguracionInicialDesktop
                    .guardarConfiguracion(
                            configuracion,
                            propiedades
                    );
        }

        System.setProperty(
                CLAVE_PASSWORD,
                passwordClaro
        );
    }

    private static Properties cargar(
            Path configuracion)
            throws IOException {

        Properties propiedades =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                configuracion,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.load(
                    reader
            );
        }

        return propiedades;
    }

    private static boolean esDesktop(
            String[] args,
            Properties propiedades) {

        if (
                contieneDesktop(
                        System.getProperty(
                                "spring.profiles.active"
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
                                && contieneDesktop(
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

        return contieneDesktop(
                propiedades.getProperty(
                        "spring.profiles.active"
                )
        );
    }

    private static boolean contieneDesktop(
            String perfiles) {

        if (perfiles == null) {
            return false;
        }

        for (
                String perfil
                        : perfiles.split(",")
        ) {

            if (
                    "desktop".equals(
                            perfil.trim()
                    )
            ) {
                return true;
            }
        }

        return false;
    }
}