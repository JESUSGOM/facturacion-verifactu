package es.jfgb.facturacion.desktop;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Properties;

public final class ConfianzaMysqlDesktop {

    static final String HOST =
            "mysql-8401.dinaserver.com";

    static final int PUERTO =
            3306;

    static final String BASE_DATOS =
            "FacturacionGombethTLS";

    static final String USUARIO =
            "gombeth_app";

    static final String SHA256_CA =
            "C4534EC810A4C183C3C5119283C3988E4234D6A9EB51F9B8CB1ADAA12E4A6305";

    private static final String RECURSO_CA =
            "/tls/mysql84-dinahosting-ca.cer";

    private static final String NOMBRE_TRUSTSTORE =
            "mysql84-dinahosting-ca.p12";

    private static final String ALIAS_CA =
            "dinahosting-mysql84-ca";

    private static final char[] PASSWORD_TRUSTSTORE =
            "GombethMysql84Ca2026".toCharArray();

    private ConfianzaMysqlDesktop() {
    }

    public static void prepararSiNecesario(
            String[] args) {

        if (!esDesktop(args)) {
            return;
        }

        try {

            String localAppData =
                    localAppData();

            X509Certificate ca =
                    cargarCaIncluida();

            validarHuella(ca);

            Path truststore =
                    rutaTruststore(
                            localAppData
                    );

            if (!truststoreValido(truststore)) {

                escribirTruststore(
                        truststore,
                        ca
                );
            }

            System.setProperty(
                    "spring.datasource.url",
                    urlJdbc(localAppData)
            );

            System.setProperty(
                    "spring.datasource.username",
                    usuarioConfigurado(localAppData)
            );

            System.setProperty(
                    "spring.jpa.hibernate.ddl-auto",
                    "validate"
            );

            System.setProperty(
                    "spring.flyway.enabled",
                    "false"
            );

            System.setProperty(
                    "spring.flyway.clean-disabled",
                    "true"
            );
        }
        catch (Exception e) {

            throw new IllegalStateException(
                    "No se ha podido preparar "
                            + "la conexion segura MySQL.",
                    e
            );
        }
    }

    static String resolverUsuario(
            Properties propiedades) {

        if (propiedades == null) {
            return USUARIO;
        }

        String usuario =
                propiedades.getProperty(
                        "spring.datasource.username"
                );

        if (
                usuario == null
                        || usuario.isBlank()
        ) {
            return USUARIO;
        }

        return usuario.trim();
    }

    static String usuarioConfigurado(
            String localAppData) {

        Path configuracion =
                ConfiguracionInicialDesktop
                        .rutaConfiguracion(
                                localAppData
                        );

        if (!Files.isRegularFile(configuracion)) {
            return USUARIO;
        }

        Properties propiedades =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                configuracion,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.load(reader);
        }
        catch (IOException e) {

            throw new IllegalStateException(
                    "No se ha podido leer "
                            + "el usuario MySQL configurado.",
                    e
            );
        }

        return resolverUsuario(
                propiedades
        );
    }

    static String urlBase() {

        return "jdbc:mysql://"
                + HOST
                + ":"
                + PUERTO
                + "/"
                + BASE_DATOS
                + "?sslMode=VERIFY_CA";
    }

    static String urlJdbc(
            String localAppData) {

        String truststoreUrl =
                rutaTruststore(
                        localAppData
                )
                        .toUri()
                        .toString();

        return urlBase()
                + "&trustCertificateKeyStoreUrl="
                + truststoreUrl
                + "&trustCertificateKeyStorePassword="
                + new String(PASSWORD_TRUSTSTORE)
                + "&trustCertificateKeyStoreType=PKCS12"
                + "&fallbackToSystemTrustStore=false"
                + "&connectTimeout=5000"
                + "&socketTimeout=5000";
    }

    static Path rutaTruststore(
            String localAppData) {

        if (
                localAppData == null
                        || localAppData.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "LOCALAPPDATA no esta disponible."
            );
        }

        return Path.of(
                localAppData,
                "Gombeth Factura",
                "config",
                NOMBRE_TRUSTSTORE
        );
    }

    static String huellaCaIncluida()
            throws Exception {

        return sha256(
                cargarCaIncluida()
        );
    }

    private static X509Certificate cargarCaIncluida()
            throws Exception {

        try (
                InputStream entrada =
                        ConfianzaMysqlDesktop.class
                                .getResourceAsStream(
                                        RECURSO_CA
                                )
        ) {

            if (entrada == null) {

                throw new IOException(
                        "No se encuentra la CA MySQL incluida."
                );
            }

            CertificateFactory factory =
                    CertificateFactory
                            .getInstance(
                                    "X.509"
                            );

            return (X509Certificate)
                    factory.generateCertificate(
                            entrada
                    );
        }
    }

    private static void validarHuella(
            X509Certificate ca)
            throws Exception {

        if (
                !SHA256_CA.equals(
                        sha256(ca)
                )
        ) {

            throw new IllegalStateException(
                    "La CA MySQL incluida no coincide "
                            + "con la huella esperada."
            );
        }
    }

    private static boolean truststoreValido(
            Path truststore) {

        if (!Files.isRegularFile(truststore)) {
            return false;
        }

        try {

            KeyStore keyStore =
                    KeyStore.getInstance(
                            "PKCS12"
                    );

            try (
                    InputStream entrada =
                            Files.newInputStream(
                                    truststore
                            )
            ) {

                keyStore.load(
                        entrada,
                        PASSWORD_TRUSTSTORE
                );
            }

            if (
                    !(keyStore.getCertificate(
                            ALIAS_CA
                    ) instanceof X509Certificate ca)
            ) {

                return false;
            }

            return SHA256_CA.equals(
                    sha256(ca)
            );
        }
        catch (Exception e) {

            return false;
        }
    }

    private static void escribirTruststore(
            Path destino,
            X509Certificate ca)
            throws Exception {

        Files.createDirectories(
                destino.getParent()
        );

        KeyStore keyStore =
                KeyStore.getInstance(
                        "PKCS12"
                );

        keyStore.load(
                null,
                PASSWORD_TRUSTSTORE
        );

        keyStore.setCertificateEntry(
                ALIAS_CA,
                ca
        );

        Path temporal =
                Files.createTempFile(
                        destino.getParent(),
                        "mysql84-ca-",
                        ".p12"
                );

        try {

            try (
                    OutputStream salida =
                            Files.newOutputStream(
                                    temporal
                            )
            ) {

                keyStore.store(
                        salida,
                        PASSWORD_TRUSTSTORE
                );
            }

            Files.move(
                    temporal,
                    destino,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
        finally {

            Files.deleteIfExists(
                    temporal
            );
        }
    }

    private static String sha256(
            X509Certificate certificado)
            throws Exception {

        byte[] digest =
                MessageDigest
                        .getInstance("SHA-256")
                        .digest(
                                certificado.getEncoded()
                        );

        StringBuilder resultado =
                new StringBuilder();

        for (byte valor : digest) {

            resultado.append(
                    String.format(
                            "%02X",
                            valor & 0xff
                    )
            );
        }

        return resultado.toString();
    }

    private static String localAppData() {

        String valor =
                System.getenv(
                        "LOCALAPPDATA"
                );

        if (
                valor == null
                        || valor.isBlank()
        ) {

            throw new IllegalStateException(
                    "LOCALAPPDATA no esta disponible."
            );
        }

        return valor;
    }

    private static boolean esDesktop(
            String[] args) {

        if (
                contieneDesktop(
                        System.getProperty(
                                "spring.profiles.active"
                        )
                )
        ) {
            return true;
        }

        if (
                contieneDesktop(
                        System.getenv(
                                "SPRING_PROFILES_ACTIVE"
                        )
                )
        ) {
            return true;
        }

        if (args != null) {

            for (String arg : args) {

                if (
                        arg != null
                                && arg.startsWith(
                                "--spring.profiles.active="
                        )
                ) {

                    String perfiles =
                            arg.substring(
                                    "--spring.profiles.active="
                                            .length()
                            );

                    if (contieneDesktop(perfiles)) {
                        return true;
                    }
                }
            }
        }

        String localAppData =
                System.getenv(
                        "LOCALAPPDATA"
                );

        if (
                localAppData == null
                        || localAppData.isBlank()
        ) {
            return false;
        }

        Path configuracion =
                Path.of(
                        localAppData,
                        "Gombeth Factura",
                        "config",
                        "application.properties"
                );

        if (!Files.isRegularFile(configuracion)) {
            return false;
        }

        Properties propiedades =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                configuracion,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.load(reader);
        }
        catch (IOException e) {

            throw new IllegalStateException(
                    "No se ha podido leer "
                            + "la configuracion desktop.",
                    e
            );
        }

        return contieneDesktop(
                propiedades.getProperty(
                        "spring.profiles.active"
                )
        );
    }

    private static boolean contieneDesktop(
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
                    "desktop".equalsIgnoreCase(
                            perfil.trim()
                    )
            ) {
                return true;
            }
        }

        return false;
    }
}