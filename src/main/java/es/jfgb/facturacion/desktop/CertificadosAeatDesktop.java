package es.jfgb.facturacion.desktop;

import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * Acceso al almacen personal de certificados de Windows
 * durante la primera ejecucion de Gombeth Factura.
 *
 * No realiza conexiones de red.
 */
final class CertificadosAeatDesktop {

    private static final String WINDOWS_MY =
            "Windows-MY";

    private CertificadosAeatDesktop() {
    }

    static String normalizarHuella(
            String huella) {

        if (
                huella == null
                        || huella.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un certificado AEAT."
            );
        }

        String normalizada =
                huella
                        .replace(":", "")
                        .replace("-", "")
                        .replaceAll("\\s+", "")
                        .toUpperCase(
                                Locale.ROOT
                        );

        if (
                !normalizada.matches(
                        "[0-9A-F]{64}"
                )
        ) {

            throw new IllegalArgumentException(
                    "La huella SHA-256 del certificado debe "
                            + "contener exactamente "
                            + "64 caracteres hexadecimales."
            );
        }

        return normalizada;
    }

    static List<CertificadoDisponible> listar() {

        try {

            KeyStore keyStore =
                    KeyStore.getInstance(
                            WINDOWS_MY
                    );

            keyStore.load(
                    null,
                    null
            );

            List<CertificadoDisponible> resultado =
                    new ArrayList<>();

            Enumeration<String> aliases =
                    keyStore.aliases();

            while (aliases.hasMoreElements()) {

                String alias =
                        aliases.nextElement();

                if (!keyStore.isKeyEntry(alias)) {
                    continue;
                }

                Certificate certificado =
                        keyStore.getCertificate(
                                alias
                        );

                if (
                        !(certificado
                                instanceof X509Certificate x509)
                ) {

                    continue;
                }

                try {

                    x509.checkValidity();
                }
                catch (Exception e) {

                    continue;
                }

                String huella =
                        calcularHuellaSha256(
                                x509
                        );

                String fechaFin =
                        x509.getNotAfter()
                                .toInstant()
                                .atZone(
                                        ZoneId.systemDefault()
                                )
                                .toLocalDate()
                                .toString();

                String descripcion =
                        x509
                                .getSubjectX500Principal()
                                .getName()
                                + " - valido hasta "
                                + fechaFin;

                resultado.add(
                        new CertificadoDisponible(
                                huella,
                                descripcion
                        )
                );
            }

            resultado.sort(
                    Comparator.comparing(
                            CertificadoDisponible::descripcion,
                            String.CASE_INSENSITIVE_ORDER
                    )
            );

            return List.copyOf(
                    resultado
            );
        }
        catch (Exception e) {

            throw new IllegalStateException(
                    "No se ha podido acceder al almacen "
                            + "personal Windows-MY.",
                    e
            );
        }
    }

    static String validarSeleccion(
            String huella) {

        String normalizada =
                normalizarHuella(
                        huella
                );

        final boolean encontrada;

        try {

            encontrada =
                    listar()
                            .stream()
                            .anyMatch(
                                    certificado ->
                                            certificado
                                                    .huellaSha256()
                                                    .equals(
                                                            normalizada
                                                    )
                            );
        }
        catch (IllegalStateException e) {

            throw new IllegalArgumentException(
                    "No se ha podido validar el certificado "
                            + "seleccionado en Windows-MY.",
                    e
            );
        }

        if (!encontrada) {

            throw new IllegalArgumentException(
                    "El certificado seleccionado ya no esta "
                            + "disponible, no esta vigente "
                            + "o no tiene clave privada."
            );
        }

        return normalizada;
    }

    private static String calcularHuellaSha256(
            X509Certificate certificado)
            throws Exception {

        MessageDigest digest =
                MessageDigest.getInstance(
                        "SHA-256"
                );

        byte[] huella =
                digest.digest(
                        certificado.getEncoded()
                );

        return HexFormat
                .of()
                .withUpperCase()
                .formatHex(
                        huella
                );
    }

    record CertificadoDisponible(
            String huellaSha256,
            String descripcion) {
    }
}