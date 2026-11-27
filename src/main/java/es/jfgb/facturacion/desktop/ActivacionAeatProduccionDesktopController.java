package es.jfgb.facturacion.desktop;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;

/**
 * Gestion local y explicita del modo AEAT PRODUCCION.
 *
 * Este controlador NO realiza conexiones con AEAT.
 *
 * Flujo:
 *
 * 1. PREPARAR
 *    - exige certificado valido;
 *    - incluye perfil aeat-prod;
 *    - mantiene envio y consulta bloqueados;
 *    - mantiene QR PRUEBAS.
 *
 * 2. ARMAR
 *    - exige perfil aeat-prod preparado;
 *    - exige certificado valido;
 *    - habilita envio;
 *    - habilita consulta;
 *    - cambia QR a PRODUCCION.
 *
 * 3. DESARMAR
 *    - bloquea envio;
 *    - bloquea consulta;
 *    - vuelve QR a PRUEBAS.
 *
 * Preparar, armar y desarmar solo modifican configuracion
 * local. No ejecutan ninguna llamada a AEAT.
 */
@RestController
@Profile("desktop & !multitenant-central")
@RequestMapping("/api/desktop/aeat-produccion")
public class ActivacionAeatProduccionDesktopController {

    static final String CLAVE_PERFILES_INCLUIDOS =
            "spring.profiles.include";

    static final String PERFIL_AEAT_PROD =
            "aeat-prod";

    static final String CLAVE_CERTIFICADO =
            "verifactu.aeat.certificado.sha256";

    static final String CLAVE_ENVIO =
            "verifactu.envio-habilitado";

    static final String CLAVE_CONSULTA =
            "verifactu.consulta-habilitada";

    static final String CLAVE_QR =
            "verifactu.qr.entorno";

    static final String CONFIRMACION_ARMADO =
            "ACTIVAR PRODUCCION AEAT";

    @GetMapping
    public EstadoAeatProduccionResponse obtener() {

        try {

            Properties propiedades =
                    CertificadoAeatDesktopController
                            .cargarConfiguracion(
                                    rutaConfiguracionReal()
                            );

            return estado(
                    propiedades,
                    false
            );
        }
        catch (IOException | IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se ha podido leer la configuracion "
                            + "AEAT de produccion.",
                    e
            );
        }
    }

    @PostMapping("/preparar")
    public EstadoAeatProduccionResponse preparar() {

        Path configuracion =
                rutaConfiguracionReal();

        try {

            Properties propiedades =
                    CertificadoAeatDesktopController
                            .cargarConfiguracion(
                                    configuracion
                            );

            String huellaValidada =
                    validarCertificadoConfigurado(
                            propiedades
                    );

            prepararConfiguracion(
                    configuracion,
                    huellaValidada
            );

            return estado(
                    CertificadoAeatDesktopController
                            .cargarConfiguracion(
                                    configuracion
                            ),
                    true
            );
        }
        catch (ResponseStatusException e) {

            throw e;
        }
        catch (IOException | IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se ha podido preparar AEAT PRODUCCION.",
                    e
            );
        }
    }

    @PostMapping("/armar")
    public EstadoAeatProduccionResponse armar(
            @RequestBody ArmadoAeatProduccionRequest request) {

        validarConfirmacionArmado(
                request == null
                        ? null
                        : request.confirmacion()
        );

        Path configuracion =
                rutaConfiguracionReal();

        try {

            Properties propiedades =
                    CertificadoAeatDesktopController
                            .cargarConfiguracion(
                                    configuracion
                            );

            if (
                    !contienePerfil(
                            propiedades.getProperty(
                                    CLAVE_PERFILES_INCLUIDOS,
                                    ""
                            ),
                            PERFIL_AEAT_PROD
                    )
            ) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Debe preparar AEAT PRODUCCION "
                                + "antes de armarla."
                );
            }

            String huellaValidada =
                    validarCertificadoConfigurado(
                            propiedades
                    );

            armarConfiguracion(
                    configuracion,
                    huellaValidada
            );

            return estado(
                    CertificadoAeatDesktopController
                            .cargarConfiguracion(
                                    configuracion
                            ),
                    true
            );
        }
        catch (ResponseStatusException e) {

            throw e;
        }
        catch (IOException | IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se ha podido armar AEAT PRODUCCION.",
                    e
            );
        }
    }

    @PostMapping("/desarmar")
    public EstadoAeatProduccionResponse desarmar() {

        Path configuracion =
                rutaConfiguracionReal();

        try {

            desarmarConfiguracion(
                    configuracion
            );

            return estado(
                    CertificadoAeatDesktopController
                            .cargarConfiguracion(
                                    configuracion
                            ),
                    true
            );
        }
        catch (IOException | IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se ha podido desarmar AEAT PRODUCCION.",
                    e
            );
        }
    }

    static void validarConfirmacionArmado(
            String confirmacion) {

        String valor =
                confirmacion == null
                        ? ""
                        : confirmacion.trim();

        if (!CONFIRMACION_ARMADO.equals(valor)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe confirmar exactamente: "
                            + CONFIRMACION_ARMADO
            );
        }
    }

    private static String validarCertificadoConfigurado(
            Properties propiedades) {

        String huella =
                propiedades.getProperty(
                        CLAVE_CERTIFICADO,
                        ""
                ).trim();

        if (huella.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe configurar primero un certificado AEAT."
            );
        }

        try {

            return CertificadosAeatDesktop
                    .validarSeleccion(
                            huella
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
                    HttpStatus.BAD_REQUEST,
                    "El certificado AEAT configurado "
                            + "no esta disponible o no es valido.",
                    e
            );
        }
    }

    static void prepararConfiguracion(
            Path configuracion,
            String huellaValidada)
            throws IOException {

        validarHuella(
                huellaValidada
        );

        String huellaNormalizada =
                CertificadosAeatDesktop
                        .normalizarHuella(
                                huellaValidada
                        );

        Properties propiedades =
                CertificadoAeatDesktopController
                        .cargarConfiguracion(
                                configuracion
                        );

        propiedades.setProperty(
                CLAVE_CERTIFICADO,
                huellaNormalizada
        );

        propiedades.setProperty(
                CLAVE_PERFILES_INCLUIDOS,
                incluirPerfil(
                        propiedades.getProperty(
                                CLAVE_PERFILES_INCLUIDOS,
                                ""
                        ),
                        PERFIL_AEAT_PROD
                )
        );

        bloquearComunicacion(
                propiedades
        );

        guardar(
                configuracion,
                propiedades
        );
    }

    static void armarConfiguracion(
            Path configuracion,
            String huellaValidada)
            throws IOException {

        validarHuella(
                huellaValidada
        );

        Properties propiedades =
                CertificadoAeatDesktopController
                        .cargarConfiguracion(
                                configuracion
                        );

        if (
                !contienePerfil(
                        propiedades.getProperty(
                                CLAVE_PERFILES_INCLUIDOS,
                                ""
                        ),
                        PERFIL_AEAT_PROD
                )
        ) {

            throw new IllegalStateException(
                    "AEAT PRODUCCION no esta preparada."
            );
        }

        propiedades.setProperty(
                CLAVE_CERTIFICADO,
                CertificadosAeatDesktop
                        .normalizarHuella(
                                huellaValidada
                        )
        );

        propiedades.setProperty(
                CLAVE_ENVIO,
                "true"
        );

        propiedades.setProperty(
                CLAVE_CONSULTA,
                "true"
        );

        propiedades.setProperty(
                CLAVE_QR,
                "PRODUCCION"
        );

        guardar(
                configuracion,
                propiedades
        );
    }

    static void desarmarConfiguracion(
            Path configuracion)
            throws IOException {

        Properties propiedades =
                CertificadoAeatDesktopController
                        .cargarConfiguracion(
                                configuracion
                        );

        bloquearComunicacion(
                propiedades
        );

        guardar(
                configuracion,
                propiedades
        );
    }

    private static void bloquearComunicacion(
            Properties propiedades) {

        propiedades.setProperty(
                CLAVE_ENVIO,
                "false"
        );

        propiedades.setProperty(
                CLAVE_CONSULTA,
                "false"
        );

        propiedades.setProperty(
                CLAVE_QR,
                "PRUEBAS"
        );
    }

    private static void guardar(
            Path configuracion,
            Properties propiedades)
            throws IOException {

        ConfiguracionInicialDesktop
                .guardarConfiguracion(
                        configuracion,
                        propiedades
                );
    }

    private static void validarHuella(
            String huella) {

        if (
                huella == null
                        || huella.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El certificado AEAT es obligatorio."
            );
        }
    }

    static String incluirPerfil(
            String perfilesActuales,
            String perfilNuevo) {

        Set<String> perfiles =
                new LinkedHashSet<>();

        if (
                perfilesActuales != null
                        && !perfilesActuales.isBlank()
        ) {

            for (
                    String perfil :
                    perfilesActuales.split(",")
            ) {

                String normalizado =
                        perfil.trim();

                if (!normalizado.isBlank()) {

                    perfiles.add(
                            normalizado
                    );
                }
            }
        }

        perfiles.add(
                perfilNuevo
        );

        return String.join(
                ",",
                perfiles
        );
    }

    static EstadoAeatProduccionResponse estado(
            Properties propiedades,
            boolean requiereReinicio) {

        boolean perfilPreparado =
                contienePerfil(
                        propiedades.getProperty(
                                CLAVE_PERFILES_INCLUIDOS,
                                ""
                        ),
                        PERFIL_AEAT_PROD
                );

        boolean certificadoConfigurado =
                !propiedades.getProperty(
                        CLAVE_CERTIFICADO,
                        ""
                ).isBlank();

        boolean envioHabilitado =
                Boolean.parseBoolean(
                        propiedades.getProperty(
                                CLAVE_ENVIO,
                                "false"
                        )
                );

        boolean consultaHabilitada =
                Boolean.parseBoolean(
                        propiedades.getProperty(
                                CLAVE_CONSULTA,
                                "false"
                        )
                );

        String qrEntorno =
                propiedades.getProperty(
                        CLAVE_QR,
                        "PRUEBAS"
                );

        boolean armado =
                perfilPreparado
                        && certificadoConfigurado
                        && envioHabilitado
                        && consultaHabilitada
                        && "PRODUCCION".equalsIgnoreCase(
                                qrEntorno
                        );

        return new EstadoAeatProduccionResponse(
                perfilPreparado,
                certificadoConfigurado,
                envioHabilitado,
                consultaHabilitada,
                qrEntorno,
                armado,
                requiereReinicio
        );
    }

    static boolean contienePerfil(
            String perfiles,
            String esperado) {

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
                    esperado.equalsIgnoreCase(
                            perfil.trim()
                    )
            ) {
                return true;
            }
        }

        return false;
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

    public record ArmadoAeatProduccionRequest(
            String confirmacion) {
    }

    public record EstadoAeatProduccionResponse(
            boolean perfilPreparado,
            boolean certificadoConfigurado,
            boolean envioHabilitado,
            boolean consultaHabilitada,
            String qrEntorno,
            boolean armado,
            boolean requiereReinicio) {
    }
}