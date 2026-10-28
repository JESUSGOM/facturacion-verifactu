package es.jfgb.facturacion.desktop;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;

/**
 * Asistente de primera ejecución de la aplicación Windows.
 *
 * Se ejecuta antes de iniciar Spring Boot y únicamente cuando
 * el launcher de escritorio está habilitado.
 */
public final class ConfiguracionInicialDesktop {

    public static final String PROPIEDAD_DESKTOP =
            "gombeth.desktop.abrir-navegador";

    public static final String PROPIEDAD_NAVEGADOR_YA_ABIERTO =
            "gombeth.desktop.navegador-ya-abierto";

    private static final int PUERTO_PREDETERMINADO =
            8081;

    private ConfiguracionInicialDesktop() {
    }

    public static boolean prepararSiNecesario(
            String[] args)
            throws Exception {

        if (!Boolean.getBoolean(PROPIEDAD_DESKTOP)) {
            return false;
        }

        Path configuracion =
                rutaConfiguracion(
                        System.getenv(
                                "LOCALAPPDATA"
                        )
                );

        if (
                Files.isRegularFile(
                        configuracion
                )
                        && Files.size(
                        configuracion
                ) > 0
        ) {

            return false;
        }

        int puerto =
                resolverPuerto(
                        args
                );

        ejecutarAsistente(
                configuracion,
                puerto
        );

        /*
         * El navegador ya está mostrando la página de
         * configuración y posteriormente redirigirá al TPV.
         *
         * Evitamos que ApplicationReady abra una segunda pestaña.
         */
        System.setProperty(
                PROPIEDAD_NAVEGADOR_YA_ABIERTO,
                "true"
        );

        return true;
    }

    static Path rutaConfiguracion(
            String localAppData) {

        if (
                localAppData == null
                        || localAppData.isBlank()
        ) {

            throw new IllegalStateException(
                    "LOCALAPPDATA no está disponible."
            );
        }

        return Path.of(
                localAppData,
                "Gombeth Factura",
                "config",
                "application.properties"
        );
    }

    static int resolverPuerto(
            String[] args) {

        return resolverPuerto(
                args,
                System.getProperty(
                        "server.port"
                ),
                System.getenv(
                        "SERVER_PORT"
                )
        );
    }

    static int resolverPuerto(
            String[] args,
            String puertoSistema,
            String puertoEntorno) {

        if (args != null) {

            for (String argumento : args) {

                if (
                        argumento != null
                                && argumento.startsWith(
                                "--server.port="
                        )
                ) {

                    Integer puerto =
                            convertirPuerto(
                                    argumento.substring(
                                            "--server.port="
                                                    .length()
                                    )
                            );

                    if (puerto != null) {
                        return puerto;
                    }
                }
            }
        }

        Integer sistema =
                convertirPuerto(
                        puertoSistema
                );

        if (sistema != null) {
            return sistema;
        }

        Integer entorno =
                convertirPuerto(
                        puertoEntorno
                );

        if (entorno != null) {
            return entorno;
        }

        return PUERTO_PREDETERMINADO;
    }

    private static Integer convertirPuerto(
            String valor) {

        if (
                valor == null
                        || valor.isBlank()
        ) {

            return null;
        }

        try {

            int puerto =
                    Integer.parseInt(
                            valor.trim()
                    );

            if (
                    puerto >= 1
                            && puerto <= 65535
            ) {

                return puerto;
            }

            return null;
        }
        catch (NumberFormatException e) {

            return null;
        }
    }

    private static void ejecutarAsistente(
            Path configuracion,
            int puerto)
            throws Exception {

        HttpServer servidor =
                HttpServer.create(
                        new InetSocketAddress(
                                InetAddress.getByName(
                                        "127.0.0.1"
                                ),
                                puerto
                        ),
                        0
                );

        CountDownLatch guardado =
                new CountDownLatch(
                        1
                );

        servidor.createContext(
                "/",
                intercambio ->
                        atender(
                                intercambio,
                                configuracion,
                                guardado
                        )
        );

        servidor.start();

        try {

            abrirNavegador(
                    "http://127.0.0.1:"
                            + puerto
                            + "/configuracion-inicial"
            );

            guardado.await();
        }
        finally {

            servidor.stop(
                    0
            );
        }
    }

    private static void atender(
            HttpExchange intercambio,
            Path configuracion,
            CountDownLatch guardado)
            throws IOException {

        String ruta =
                intercambio
                        .getRequestURI()
                        .getPath();

        if (
                "/favicon.ico".equals(
                        ruta
                )
        ) {

            intercambio.sendResponseHeaders(
                    204,
                    -1
            );

            intercambio.close();

            return;
        }

        if (
                "GET".equalsIgnoreCase(
                        intercambio.getRequestMethod()
                )
        ) {

            responderHtml(
                    intercambio,
                    200,
                    formulario(
                            ""
                    )
            );

            return;
        }

        if (
                !"POST".equalsIgnoreCase(
                        intercambio.getRequestMethod()
                )
        ) {

            responderHtml(
                    intercambio,
                    405,
                    "Método no permitido"
            );

            return;
        }

        try {

            String cuerpo =
                    new String(
                            intercambio
                                    .getRequestBody()
                                    .readAllBytes(),
                            StandardCharsets.UTF_8
                    );

            Map<String, String> datos =
                    parsearFormulario(
                            cuerpo
                    );

            Properties propiedades =
                    crearPropiedades(
                            datos
                    );

            guardarConfiguracion(
                    configuracion,
                    propiedades
            );

            responderHtml(
                    intercambio,
                    200,
                    paginaGuardada()
            );

            guardado.countDown();
        }
        catch (IllegalArgumentException e) {

            responderHtml(
                    intercambio,
                    400,
                    formulario(
                            escaparHtml(
                                    e.getMessage()
                            )
                    )
            );
        }
    }

    static Properties crearPropiedades(
            Map<String, String> datos) {

        String dbUrl =
                obligatorio(
                        datos,
                        "dbUrl",
                        "La URL JDBC de MySQL es obligatoria."
                );

        if (
                !dbUrl.startsWith(
                        "jdbc:mysql://"
                )
        ) {

            throw new IllegalArgumentException(
                    "La URL debe comenzar por jdbc:mysql://"
            );
        }

        String dbUsuario =
                obligatorio(
                        datos,
                        "dbUsuario",
                        "El usuario MySQL es obligatorio."
                );

        String dbPassword =
                obligatorioSinRecortar(
                        datos,
                        "dbPassword",
                        "La contraseña MySQL es obligatoria."
                );

        String nombreRazon =
                obligatorio(
                        datos,
                        "nombreRazon",
                        "La razón social del sistema es obligatoria."
                );

        String nif =
                obligatorio(
                        datos,
                        "nif",
                        "El NIF del sistema es obligatorio."
                );

        String idSistema =
                obligatorio(
                        datos,
                        "idSistema",
                        "El identificador del sistema es obligatorio."
                );

        String version =
                obligatorio(
                        datos,
                        "version",
                        "La versión del sistema es obligatoria."
                );

        Properties propiedades =
                new Properties();

        propiedades.setProperty(
                "spring.profiles.active",
                "prod,desktop"
        );

        propiedades.setProperty(
                "server.address",
                "127.0.0.1"
        );

        propiedades.setProperty(
                "server.port",
                "8081"
        );

        propiedades.setProperty(
                "spring.datasource.url",
                dbUrl
        );

        propiedades.setProperty(
                "spring.datasource.username",
                dbUsuario
        );

        propiedades.setProperty(
                "spring.datasource.password",
                ProteccionDpapiWindows.proteger(dbPassword)
        );

        propiedades.setProperty(
                "spring.jpa.hibernate.ddl-auto",
                "validate"
        );

        propiedades.setProperty(
                "spring.flyway.enabled",
                "false"
        );

        propiedades.setProperty(
                "spring.flyway.clean-disabled",
                "true"
        );

        propiedades.setProperty(
                "verifactu.sistema.nombre-razon",
                nombreRazon
        );

        propiedades.setProperty(
                "verifactu.sistema.nif",
                nif
        );

        propiedades.setProperty(
                "verifactu.sistema.nombre-sistema",
                "Gombeth Factura"
        );

        propiedades.setProperty(
                "verifactu.sistema.id-sistema",
                idSistema
        );

        propiedades.setProperty(
                "verifactu.sistema.version",
                version
        );

        propiedades.setProperty(
                "verifactu.sistema.solo-verifactu",
                "S"
        );

        propiedades.setProperty(
                "verifactu.sistema.multi-ot",
                "S"
        );

        propiedades.setProperty(
                "verifactu.aeat.certificado.sha256",
                ""
        );

        /*
         * CERROJOS:
         *
         * La primera configuración nunca habilita comunicación
         * con AEAT.
         */
        propiedades.setProperty(
                "verifactu.envio-habilitado",
                "false"
        );

        propiedades.setProperty(
                "verifactu.consulta-habilitada",
                "false"
        );

        propiedades.setProperty(
                "verifactu.qr.entorno",
                "PRUEBAS"
        );

        return propiedades;
    }

    private static String obligatorio(
            Map<String, String> datos,
            String clave,
            String mensaje) {

        String valor =
                datos.get(
                        clave
                );

        if (
                valor == null
                        || valor.isBlank()
        ) {

            throw new IllegalArgumentException(
                    mensaje
            );
        }

        return valor.trim();
    }

    private static String obligatorioSinRecortar(
            Map<String, String> datos,
            String clave,
            String mensaje) {

        String valor =
                datos.get(
                        clave
                );

        if (
                valor == null
                        || valor.isBlank()
        ) {

            throw new IllegalArgumentException(
                    mensaje
            );
        }

        return valor;
    }

    private static Map<String, String> parsearFormulario(
            String cuerpo) {

        Map<String, String> resultado =
                new HashMap<>();

        if (
                cuerpo == null
                        || cuerpo.isBlank()
        ) {

            return resultado;
        }

        String[] pares =
                cuerpo.split(
                        "&"
                );

        for (String par : pares) {

            int separador =
                    par.indexOf(
                            '='
                    );

            String clave;
            String valor;

            if (separador < 0) {

                clave =
                        par;

                valor =
                        "";
            }
            else {

                clave =
                        par.substring(
                                0,
                                separador
                        );

                valor =
                        par.substring(
                                separador + 1
                        );
            }

            resultado.put(
                    URLDecoder.decode(
                            clave,
                            StandardCharsets.UTF_8
                    ),
                    URLDecoder.decode(
                            valor,
                            StandardCharsets.UTF_8
                    )
            );
        }

        return resultado;
    }

    static void guardarConfiguracion(
            Path configuracion,
            Properties propiedades)
            throws IOException {

        Files.createDirectories(
                configuracion.getParent()
        );

        Path temporal =
                configuracion.resolveSibling(
                        "application.properties.tmp"
                );

        try (
                Writer writer =
                        Files.newBufferedWriter(
                                temporal,
                                StandardCharsets.UTF_8,
                                StandardOpenOption.CREATE,
                                StandardOpenOption.TRUNCATE_EXISTING,
                                StandardOpenOption.WRITE
                        )
        ) {

            propiedades.store(
                    writer,
                    "Gombeth Factura - configuración local"
            );
        }

        try {

            Files.move(
                    temporal,
                    configuracion,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );
        }
        catch (AtomicMoveNotSupportedException e) {

            Files.move(
                    temporal,
                    configuracion,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    private static void responderHtml(
            HttpExchange intercambio,
            int estado,
            String html)
            throws IOException {

        byte[] bytes =
                html.getBytes(
                        StandardCharsets.UTF_8
                );

        intercambio
                .getResponseHeaders()
                .set(
                        "Content-Type",
                        "text/html; charset=utf-8"
                );

        intercambio
                .getResponseHeaders()
                .set(
                        "Cache-Control",
                        "no-store"
                );

        intercambio.sendResponseHeaders(
                estado,
                bytes.length
        );

        try (
                OutputStream salida =
                        intercambio.getResponseBody()
        ) {

            salida.write(
                    bytes
            );
        }
    }

    private static String formulario(
            String error) {

        String version =
                System.getProperty(
                        "jpackage.app-version",
                        "1.0.0"
                );

        String bloqueError =
                error == null
                        || error.isBlank()
                        ? ""
                        : "<div class=\"error\">"
                        + error
                        + "</div>";

        return """
                <!doctype html>
                <html lang="es">
                <head>
                    <meta charset="utf-8">
                    <meta name="viewport"
                          content="width=device-width,initial-scale=1">
                    <title>Gombeth Factura - Configuración inicial</title>
                    <style>
                        * { box-sizing: border-box; }
                        body {
                            margin: 0;
                            font-family: Arial, sans-serif;
                            background: #f3f6f9;
                            color: #172033;
                        }
                        .cabecera {
                            background: #102a43;
                            color: white;
                            padding: 18px 28px;
                            font-size: 20px;
                            font-weight: bold;
                        }
                        .contenedor {
                            width: min(820px, calc(100% - 32px));
                            margin: 30px auto;
                            background: white;
                            border: 1px solid #d9e2ec;
                            border-radius: 12px;
                            padding: 28px;
                            box-shadow: 0 5px 20px rgba(0,0,0,.06);
                        }
                        h1 { margin-top: 0; }
                        h2 {
                            margin-top: 28px;
                            font-size: 17px;
                            border-bottom: 1px solid #e5eaf0;
                            padding-bottom: 8px;
                        }
                        label {
                            display: block;
                            margin-top: 14px;
                            font-weight: 600;
                        }
                        input {
                            width: 100%;
                            margin-top: 6px;
                            padding: 10px 12px;
                            border: 1px solid #bcccdc;
                            border-radius: 7px;
                            font-size: 14px;
                        }
                        button {
                            margin-top: 26px;
                            padding: 12px 20px;
                            border: 0;
                            border-radius: 7px;
                            background: #164e86;
                            color: white;
                            font-weight: bold;
                            cursor: pointer;
                        }
                        .nota {
                            background: #eef5fb;
                            border-left: 4px solid #2878b5;
                            padding: 12px;
                            margin-bottom: 18px;
                        }
                        .seguridad {
                            background: #f0f8f2;
                            border-left: 4px solid #39814c;
                            padding: 12px;
                            margin-top: 20px;
                        }
                        .error {
                            background: #fff1f0;
                            border: 1px solid #e8a19a;
                            padding: 12px;
                            border-radius: 7px;
                            margin-bottom: 18px;
                        }
                    </style>
                </head>
                <body>
                <div class="cabecera">
                    GF &nbsp; Gombeth Factura
                </div>
                <main class="contenedor">
                    <h1>Configuración inicial</h1>

                    <div class="nota">
                        Esta pantalla aparece porque Gombeth Factura
                        se ejecuta por primera vez en este equipo.
                    </div>

                    {{ERROR}}

                    <form method="post"
                          action="/configuracion-inicial">

                        <h2>Base de datos MySQL</h2>

                        <label>URL JDBC</label>
                        <input name="dbUrl"
                               required
                               placeholder="jdbc:mysql://servidor:3306/base?sslMode=REQUIRED">

                        <label>Usuario MySQL</label>
                        <input name="dbUsuario"
                               required>

                        <label>Contraseña MySQL</label>
                        <input name="dbPassword"
                               type="password"
                               required>

                        <h2>Identificación del sistema</h2>

                        <label>Nombre / razón social</label>
                        <input name="nombreRazon"
                               required>

                        <label>NIF</label>
                        <input name="nif"
                               required>

                        <label>Identificador del sistema</label>
                        <input name="idSistema"
                               value="GF"
                               required>

                        <label>Versión</label>
                        <input name="version"
                               value="{{VERSION}}"
                               required>

                        <div class="seguridad">
                            La comunicación real con AEAT permanecerá
                            desactivada. Esta configuración no habilita
                            ni envíos ni consultas VERI*FACTU.
                        </div>

                        <button type="submit">
                            Guardar y abrir Gombeth Factura
                        </button>
                    </form>
                </main>
                </body>
                </html>
                """
                .replace(
                        "{{ERROR}}",
                        bloqueError
                )
                .replace(
                        "{{VERSION}}",
                        escaparHtml(
                                version
                        )
                );
    }

    private static String paginaGuardada() {

        return """
                <!doctype html>
                <html lang="es">
                <head>
                    <meta charset="utf-8">
                    <meta name="viewport"
                          content="width=device-width,initial-scale=1">
                    <title>Gombeth Factura</title>
                    <style>
                        body {
                            font-family: Arial, sans-serif;
                            background: #f3f6f9;
                            color: #172033;
                            text-align: center;
                            padding-top: 90px;
                        }
                        .caja {
                            display: inline-block;
                            background: white;
                            border: 1px solid #d9e2ec;
                            border-radius: 12px;
                            padding: 34px 50px;
                        }
                    </style>
                </head>
                <body>
                    <div class="caja">
                        <h1>Configuración guardada</h1>
                        <p>Gombeth Factura se está iniciando...</p>
                        <p>Esta pantalla se abrirá automáticamente
                           cuando la aplicación esté preparada.</p>
                    </div>

                    <script>
                        setInterval(async function () {
                            try {
                                const respuesta =
                                    await fetch(
                                        '/actuator/health',
                                        { cache: 'no-store' }
                                    );

                                if (respuesta.ok) {
                                    window.location.href = '/';
                                }
                            }
                            catch (e) {
                                // Spring Boot todavía está arrancando.
                            }
                        }, 1500);
                    </script>
                </body>
                </html>
                """;
    }

    private static String escaparHtml(
            String valor) {

        if (valor == null) {
            return "";
        }

        return valor
                .replace(
                        "&",
                        "&amp;"
                )
                .replace(
                        "<",
                        "&lt;"
                )
                .replace(
                        ">",
                        "&gt;"
                )
                .replace(
                        "\"",
                        "&quot;"
                )
                .replace(
                        "'",
                        "&#39;"
                );
    }

    private static void abrirNavegador(
            String url)
            throws IOException {

        new ProcessBuilder(
                "cmd.exe",
                "/c",
                "start",
                "",
                url
        ).start();
    }
}