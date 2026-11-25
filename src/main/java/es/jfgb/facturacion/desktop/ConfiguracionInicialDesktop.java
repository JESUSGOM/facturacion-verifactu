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
            boolean mysqlLocal =
                    PerfilMysqlLocalDesktop.activo(
                            null
                    );
            boolean certificadoObligatorio =
                    PerfilAeatDesktop.activo(
                            null
                    );

            String certificadoSolicitado =
                    datos.get(
                            "certificadoSha256"
                    );

            if (
                    certificadoObligatorio
                            || !mysqlLocal
                            || (
                                certificadoSolicitado != null
                                        && !certificadoSolicitado.isBlank()
                            )
            ) {

                datos.put(
                        "certificadoSha256",
                        CertificadosAeatDesktop
                                .validarSeleccion(
                                        certificadoSolicitado
                                )
                );
            }
Properties propiedades =
                    crearPropiedades(
                            datos,
                            mysqlLocal,
                            certificadoObligatorio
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

        return crearPropiedades(
                datos,
                PerfilMysqlLocalDesktop.activo(
                        null
                )
        );
    }

    static Properties crearPropiedades(
            Map<String, String> datos,
            boolean mysqlLocal) {

        return crearPropiedades(
                datos,
                mysqlLocal,
                false
        );
    }

    static Properties crearPropiedades(
            Map<String, String> datos,
            boolean mysqlLocal,
            boolean certificadoObligatorio) {

        if (!mysqlLocal) {

            return crearPropiedadesRemoto(
                    datos,
                    true
            );
        }

        /*
         * Reutilizamos la construccion comun de las propiedades
         * fiscales y de seguridad del asistente existente.
         *
         * Las credenciales siguientes son exclusivamente valores
         * internos transitorios. Se eliminan del objeto Properties
         * antes de persistirlo y nunca llegan a application.properties.
         */
        Map<String, String> datosLocal =
                new HashMap<>(
                        datos
                );

        datosLocal.put(
                "dbUsuario",
                ConfiguracionMysqlLocalDesktop.USUARIO
        );

        datosLocal.put(
                "dbPassword",
                "MYSQL_LOCAL_NO_PERSISTIR"
        );

        Properties propiedades =
                crearPropiedadesRemoto(
                        datosLocal,
                        certificadoObligatorio
                );

        propiedades.setProperty(
                "spring.profiles.active",
                "prod,desktop,mysql-local"
        );

        propiedades.remove(
                "spring.datasource.url"
        );

        propiedades.remove(
                "spring.datasource.username"
        );

        propiedades.remove(
                "spring.datasource.password"
        );

        return propiedades;
    }

    private static Properties crearPropiedadesRemoto(
            Map<String, String> datos,
            boolean certificadoObligatorio) {
        String dbUrl =
                ConfianzaMysqlDesktop.urlBase();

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
        String certificadoSolicitado =
                certificadoObligatorio
                        ? obligatorio(
                                datos,
                                "certificadoSha256",
                                "Debe seleccionar un certificado AEAT."
                        )
                        : datos.get(
                                "certificadoSha256"
                        );

        String certificadoSha256;

        if (
                certificadoSolicitado == null
                        || certificadoSolicitado.isBlank()
        ) {

            certificadoSha256 =
                    "";
        }
        else {

            certificadoSha256 =
                    CertificadosAeatDesktop
                            .normalizarHuella(
                                    certificadoSolicitado
                            );
        }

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
                IdentidadProductorSif.NOMBRE_RAZON
        );

        propiedades.setProperty(
                "verifactu.sistema.nif",
                IdentidadProductorSif.NIF
        );

        propiedades.setProperty(
                "verifactu.sistema.nombre-sistema",
                IdentidadProductorSif.NOMBRE_SISTEMA
        );

        propiedades.setProperty(
                "verifactu.sistema.id-sistema",
                IdentidadProductorSif.ID_SISTEMA
        );

        propiedades.setProperty(
                "verifactu.sistema.version",
                IdentidadProductorSif.VERSION
        );

        propiedades.setProperty(
                "verifactu.sistema.solo-verifactu",
                IdentidadProductorSif.SOLO_VERIFACTU
        );

        propiedades.setProperty(
                "verifactu.sistema.multi-ot",
                IdentidadProductorSif.MULTI_OT
        );

        propiedades.setProperty(
                "verifactu.aeat.certificado.sha256",
                certificadoSha256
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

    /**
     * Adapta el asistente inicial al perfil comercial mysql-local.
     *
     * La BBDD ya esta aprovisionada en el propio equipo y sus
     * credenciales se gestionan mediante DPAPI.
     *
     * El certificado AEAT puede quedar pendiente durante el primer
     * arranque. Los envios y consultas permanecen bloqueados.
     */
    static String adaptarHtmlMysqlLocal(
            String html,
            boolean mysqlLocal) {

        if (
                !mysqlLocal
                        || html == null
                        || html.isEmpty()
        ) {
            return html;
        }

        String resultado =
                html;

        resultado =
                resultado.replace(
                        "Servidor MySQL: mysql-8401.dinaserver.com<br>",
                        "Servidor MySQL: 127.0.0.1<br>"
                );

        resultado =
                resultado.replace(
                        "Base de datos: FacturacionGombethTLS<br>",
                        "Base de datos: GombethFactura<br>"
                );

        resultado =
                resultado.replace(
                        "Seguridad: TLS con VERIFY_CA",
                        "Acceso: local, solo en este equipo"
                );

        /*
         * El selector permanece visible por si el cliente ya tiene
         * instalado su certificado. Solo eliminamos el required.
         */
        /*
         * En mysql-local las credenciales de BBDD se gestionan
         * internamente mediante DPAPI.
         *
         * Estos controles permanecen en el formulario base para
         * conservar intacto el modo remoto, pero en el formulario
         * local están ocultos y no deben bloquear la validacion HTML5.
         */
        resultado =
                resultado.replaceFirst(
                        "(?s)(<input name=\"dbUsuario\"[^>]*?)\\s+required([^>]*>)",
                        "$1$2"
                );

        resultado =
                resultado.replaceFirst(
                        "(?s)(<input name=\"dbPassword\"[^>]*?)\\s+required([^>]*>)",
                        "$1$2"
                );
        resultado =
                resultado.replaceFirst(
                        "(?s)(<select name=\"certificadoSha256\"\\s*)required",
                        "$1"
                );

        /*
         * Cuando Windows-MY no contiene certificados, el valor vacio
         * debe ser seleccionable para completar el primer arranque.
         */
        resultado =
                resultado.replace(
                        "<option value=\"\" disabled selected>",
                        "<option value=\"\" selected>"
                );

        /*
         * Añadimos una indicacion local sin depender de la maquetacion
         * exacta del parrafo existente.
         */
        resultado =
                resultado.replace(
                        "La comunicación real con AEAT permanecerá",
                        "El certificado AEAT puede configurarse mas adelante, "
                                + "antes de habilitar VERI*FACTU.<br>"
                                + "La comunicación real con AEAT permanecerá"
                );

        String estilo = """
                <style id="gombeth-mysql-local">
                input[name="dbUsuario"],
                input[name="dbPassword"],
                label:has(+ input[name="dbUsuario"]),
                label:has(+ input[name="dbPassword"]),
                label:has(input[name="dbUsuario"]),
                label:has(input[name="dbPassword"]),
                div:has(input[name="dbUsuario"]),
                div:has(input[name="dbPassword"]) {
                    display: none !important;
                }
                </style>
                """;

        if (resultado.contains("</head>")) {

            return resultado.replace(
                    "</head>",
                    estilo + "</head>"
            );
        }

        return estilo + resultado;
    }
    private static void responderHtml(
            HttpExchange intercambio,
            int estado,
            String html)
            throws IOException {

        String htmlRespuesta =
                adaptarHtmlMysqlLocal(
                        html,
                        PerfilMysqlLocalDesktop.activo(
                                null
                        )
                );

        byte[] bytes =
                htmlRespuesta.getBytes(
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
    private static String opcionesCertificadosAeat() {

        try {

            var certificados =
                    CertificadosAeatDesktop.listar();

            if (certificados.isEmpty()) {

                return """
                        <option value="" disabled selected>
                            No se encontraron certificados vigentes
                            con clave privada en Windows-MY
                        </option>
                        """;
            }

            StringBuilder opciones =
                    new StringBuilder(
                            """
                            <option value="" disabled selected>
                                Seleccione un certificado
                            </option>
                            """
                    );

            for (
                    CertificadosAeatDesktop
                            .CertificadoDisponible certificado
                    : certificados
            ) {

                opciones
                        .append(
                                "<option value=\""
                        )
                        .append(
                                certificado.huellaSha256()
                        )
                        .append(
                                "\">"
                        )
                        .append(
                                escaparHtml(
                                        certificado.descripcion()
                                )
                        )
                        .append(
                                "</option>"
                        );
            }

            return opciones.toString();
        }
        catch (IllegalStateException e) {

            return """
                    <option value="" disabled selected>
                        No se pudo acceder al almacen Windows-MY
                    </option>
                    """;
        }
    }

    private static String formulario(
            String error) {

        String version =
                System.getProperty(
                        "jpackage.app-version",
                        "1.0.3.0"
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

                        <div class="seguridad">
                            Servidor MySQL: mysql-8401.dinaserver.com<br>
                            Base de datos: FacturacionGombethTLS<br>
                            Seguridad: TLS con VERIFY_CA
                        </div>

                        <label>Usuario MySQL</label>
                        <input name="dbUsuario"
                               type="text"
                               value="gombeth_app"
                               autocomplete="username"
                               required>

                        <label>Contraseña MySQL</label>
                        <input name="dbPassword"
                               type="password"
                               required>
                        <h2>Sistema VERI*FACTU</h2>

                        <div class="seguridad">
                            Productor del sistema informático (SIF): Jesús Francisco Gómez Bethencourt<br>
                            NIF: 42086955Z<br>
                            Producto: Gombeth Factura<br>
                            Identificador SIF: GF<br>
                            Versión: 1.0.3.0
                        </div>
                        <h2>Certificado para comunicaciones con AEAT</h2>

                        <label>Certificado del emisor o representante autorizado</label>

                        <select name="certificadoSha256"
                                required
                                style="width:100%;
                                       padding:11px;
                                       margin:6px 0 18px 0;
                                       border:1px solid #cbd5e1;
                                       border-radius:8px;
                                       background:white;">
                            {{CERTIFICADOS_AEAT}}
                        </select>

                        <div class="seguridad">
                            Seleccione el certificado del emisor de las
                            facturas o de su representante autorizado.
                            Debe estar vigente y disponer de clave privada.
                            Gombeth Factura no copia ni almacena el
                            certificado ni su clave privada; únicamente
                            guarda su huella SHA-256 para identificarlo
                            en el almacen personal Windows-MY.
                        </div>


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
                )
                .replace(
                        "{{CERTIFICADOS_AEAT}}",
                        opcionesCertificadosAeat()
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