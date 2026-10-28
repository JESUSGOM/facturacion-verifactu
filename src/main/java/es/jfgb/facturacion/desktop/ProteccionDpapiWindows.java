package es.jfgb.facturacion.desktop;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;

import com.sun.jna.platform.win32.Crypt32Util;
import com.sun.jna.platform.win32.WinCrypt;

final class ProteccionDpapiWindows {

    static final String PREFIJO = "DPAPI:";

    private ProteccionDpapiWindows() {
    }

    static String proteger(String valor) {

        validarWindows();

        if (valor == null) {
            throw new IllegalArgumentException(
                    "El valor a proteger no puede ser nulo"
            );
        }

        byte[] claro =
                valor.getBytes(
                        StandardCharsets.UTF_8
                );

        try {

            byte[] protegido =
                    Crypt32Util.cryptProtectData(
                            claro,
                            WinCrypt.CRYPTPROTECT_UI_FORBIDDEN
                    );

            try {

                return PREFIJO
                        + Base64.getEncoder()
                                .encodeToString(
                                        protegido
                                );
            }
            finally {

                Arrays.fill(
                        protegido,
                        (byte) 0
                );
            }
        }
        finally {

            Arrays.fill(
                    claro,
                    (byte) 0
            );
        }
    }

    static String desproteger(
            String valorProtegido) {

        validarWindows();

        if (
                valorProtegido == null
                        || !valorProtegido.startsWith(
                                PREFIJO
                        )
        ) {

            throw new IllegalArgumentException(
                    "La credencial no tiene formato DPAPI"
            );
        }

        byte[] protegido =
                Base64.getDecoder()
                        .decode(
                                valorProtegido.substring(
                                        PREFIJO.length()
                                )
                        );

        try {

            byte[] claro =
                    Crypt32Util.cryptUnprotectData(
                            protegido,
                            WinCrypt.CRYPTPROTECT_UI_FORBIDDEN
                    );

            try {

                return new String(
                        claro,
                        StandardCharsets.UTF_8
                );
            }
            finally {

                Arrays.fill(
                        claro,
                        (byte) 0
                );
            }
        }
        finally {

            Arrays.fill(
                    protegido,
                    (byte) 0
            );
        }
    }

    static boolean estaProtegido(
            String valor) {

        return valor != null
                && valor.startsWith(
                        PREFIJO
                );
    }

    private static void validarWindows() {

        String sistema =
                System.getProperty(
                                "os.name",
                                ""
                        )
                        .toLowerCase(
                                Locale.ROOT
                        );

        if (!sistema.contains("windows")) {

            throw new IllegalStateException(
                    "DPAPI solo esta disponible en Windows"
            );
        }
    }
}