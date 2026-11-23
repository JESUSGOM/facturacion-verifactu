package es.jfgb.facturacion.desktop;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/**
 * Mantenimiento local del certificado utilizado por Gombeth
 * Factura para una futura comunicacion con AEAT.
 *
 * No utiliza BBDD ni realiza conexiones con AEAT.
 * Solo guarda la huella SHA-256 del certificado Windows-MY.
 */
@RestController
@Profile("desktop & !multitenant-central")
@RequestMapping("/api/desktop/certificado-aeat")
public class CertificadoAeatDesktopController {

    static final String CLAVE_CERTIFICADO =
            "verifactu.aeat.certificado.sha256";

    static final String CLAVE_ENVIO =
            "verifactu.envio-habilitado";

    static final String CLAVE_CONSULTA =
            "verifactu.consulta-habilitada";

    static final String CLAVE_QR_ENTORNO =
            "verifactu.qr.entorno";

    @GetMapping
    public CertificadoAeatEstadoResponse obtener() {

        try {

            Path configuracion =
                    rutaConfiguracionReal();

            Properties propiedades =
                    cargarConfiguracion(
                            configuracion
                    );

            String huellaActual =
                    propiedades.getProperty(
                            CLAVE_CERTIFICADO,
                            ""
                    ).trim();

            List<CertificadoAeatOpcionResponse> certificados =
                    CertificadosAeatDesktop
                            .listar()
                            .stream()
                            .map(
                                    certificado ->
                                            new CertificadoAeatOpcionResponse(
                                                    certificado.huellaSha256(),
                                                    certificado.descripcion()
                                            )
                            )
                            .toList();

            boolean disponible =
                    !huellaActual.isBlank()
                            && certificados
                            .stream()
                            .anyMatch(
                                    certificado ->
                                            certificado
                                                    .huellaSha256()
                                                    .equals(
                                                            huellaActual
                                                    )
                            );

            return new CertificadoAeatEstadoResponse(
                    !huellaActual.isBlank(),
                    disponible,
                    huellaActual,
                    certificados,
                    false
            );
        }
        catch (IOException | IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se ha podido leer la configuracion "
                            + "del certificado AEAT.",
                    e
            );
        }
    }

    @PutMapping
    public CertificadoAeatEstadoResponse guardar(
            @RequestBody
            CertificadoAeatGuardarRequest request) {

        if (
                request == null
                        || request.huellaSha256() == null
                        || request.huellaSha256().isBlank()
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe seleccionar un certificado."
            );
        }

        final String huellaValidada;

        try {

            huellaValidada =
                    CertificadosAeatDesktop
                            .validarSeleccion(
                                    request.huellaSha256()
                            );
        }
        catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage(),
                    e
            );
        }
        catch (IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se ha podido validar el certificado "
                            + "en Windows-MY.",
                    e
            );
        }

        try {

            guardarCertificado(
                    rutaConfiguracionReal(),
                    huellaValidada
            );
        }
        catch (IOException | IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se ha podido guardar la configuracion "
                            + "del certificado AEAT.",
                    e
            );
        }

        CertificadoAeatEstadoResponse estado =
                obtener();

        return new CertificadoAeatEstadoResponse(
                estado.configurado(),
                estado.disponible(),
                estado.certificadoSha256(),
                estado.certificados(),
                true
        );
    }

    static void guardarCertificado(
            Path configuracion,
            String huella)
            throws IOException {

        String normalizada =
                CertificadosAeatDesktop
                        .normalizarHuella(
                                huella
                        );

        Properties propiedades =
                cargarConfiguracion(
                        configuracion
                );

        propiedades.setProperty(
                CLAVE_CERTIFICADO,
                normalizada
        );

        /*
         * Elegir certificado no habilita AEAT.
         */
        propiedades.setProperty(
                CLAVE_ENVIO,
                "false"
        );

        propiedades.setProperty(
                CLAVE_CONSULTA,
                "false"
        );

        propiedades.setProperty(
                CLAVE_QR_ENTORNO,
                "PRUEBAS"
        );

        ConfiguracionInicialDesktop
                .guardarConfiguracion(
                        configuracion,
                        propiedades
                );
    }

    static Properties cargarConfiguracion(
            Path configuracion)
            throws IOException {

        if (
                configuracion == null
                        || !Files.isRegularFile(
                                configuracion
                        )
                        || Files.size(
                                configuracion
                        ) == 0L
        ) {

            throw new IllegalStateException(
                    "No existe una configuracion "
                            + "de escritorio valida."
            );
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

            propiedades.load(
                    reader
            );
        }

        return propiedades;
    }

    private static Path rutaConfiguracionReal() {

        String localAppData =
                System.getenv(
                        "LOCALAPPDATA"
                );

        if (
                localAppData == null
                        || localAppData.isBlank()
        ) {

            throw new IllegalStateException(
                    "LOCALAPPDATA no esta disponible."
            );
        }

        return ConfiguracionInicialDesktop
                .rutaConfiguracion(
                        localAppData
                );
    }

    public record CertificadoAeatGuardarRequest(
            String huellaSha256) {
    }

    public record CertificadoAeatOpcionResponse(
            String huellaSha256,
            String descripcion) {
    }

    public record CertificadoAeatEstadoResponse(
            boolean configurado,
            boolean disponible,
            String certificadoSha256,
            List<CertificadoAeatOpcionResponse> certificados,
            boolean requiereReinicio) {
    }
}