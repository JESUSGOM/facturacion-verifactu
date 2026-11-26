package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;

@Service
public class SubsanacionVerifactuService {

    private final EmpresaRepository empresaRepository;
    private final RegistroFacturacionRepository registroRepository;
    private final HuellaVerifactuService huellaVerifactuService;

    public SubsanacionVerifactuService(
            EmpresaRepository empresaRepository,
            RegistroFacturacionRepository registroRepository,
            HuellaVerifactuService huellaVerifactuService) {

        this.empresaRepository = empresaRepository;
        this.registroRepository = registroRepository;
        this.huellaVerifactuService = huellaVerifactuService;
    }

    @Transactional
    public RegistroFacturacion crear(
            Long empresaId,
            Long registroRechazadoId) {

        Empresa empresa =
                empresaRepository
                        .findConBloqueo(empresaId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Empresa no encontrada"
                                ));

        RegistroFacturacion origen =
                registroRepository
                        .findConBloqueo(
                                empresaId,
                                registroRechazadoId
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Registro VERI*FACTU no encontrado"
                                ));

        if (
                origen.getTipoRegistro()
                        != TipoRegistroFacturacion.ALTA
        ) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Solo puede subsanarse un registro "
                            + "VERI*FACTU de ALTA"
            );
        }

        if (
                origen.getEstadoEnvio()
                        != EstadoEnvioRegistro.RECHAZADO
        ) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Solo puede subsanarse un registro "
                            + "VERI*FACTU RECHAZADO"
            );
        }

        if (
                registroRepository
                        .existsByOrigenSubsanacion_Id(
                                registroRechazadoId
                        )
        ) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El registro rechazado ya dispone "
                            + "de una subsanacion"
            );
        }

        RegistroFacturacion anterior =
                registroRepository
                        .findTopByEmpresa_IdOrderByIdDesc(
                                empresaId
                        )
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "No existe registro anterior "
                                                + "para encadenar "
                                                + "la subsanacion"
                                ));

        String huellaAnterior =
                anterior.getHuella();

        if (
                huellaAnterior == null
                        || huellaAnterior.isBlank()
        ) {

            throw new IllegalStateException(
                    "El ultimo registro VERI*FACTU "
                            + "no dispone de huella"
            );
        }

        OffsetDateTime fechaHoraGeneracion =
                OffsetDateTime.now()
                        .withNano(0);

        String huella =
                huellaVerifactuService
                        .calcularAlta(
                                origen.getNifEmisor(),
                                origen.getNumSerieFactura(),
                                origen.getFechaExpedicion(),
                                origen.getTipoFactura(),
                                origen.getCuotaTotal(),
                                origen.getImporteTotal(),
                                huellaAnterior,
                                fechaHoraGeneracion
                        );

        RegistroFacturacion nuevo =
                new RegistroFacturacion();

        nuevo.setEmpresa(
                empresa
        );

        nuevo.setFactura(
                origen.getFactura()
        );

        nuevo.setTipoRegistro(
                TipoRegistroFacturacion.ALTA
        );

        nuevo.setSubsanacion(
                "S"
        );

        nuevo.setRechazoPrevio(
                "X"
        );

        nuevo.setOrigenSubsanacion(
                origen
        );

        nuevo.setNifEmisor(
                origen.getNifEmisor()
        );

        nuevo.setSerie(
                origen.getSerie()
        );

        nuevo.setNumero(
                origen.getNumero()
        );

        nuevo.setNumSerieFactura(
                origen.getNumSerieFactura()
        );

        nuevo.setFechaExpedicion(
                origen.getFechaExpedicion()
        );

        nuevo.setTipoFactura(
                origen.getTipoFactura()
        );

        nuevo.setTipoRectificativa(
                origen.getTipoRectificativa()
        );

        nuevo.setBaseRectificada(
                origen.getBaseRectificada()
        );

        nuevo.setCuotaRectificada(
                origen.getCuotaRectificada()
        );

        nuevo.setCuotaRecargoRectificada(
                origen.getCuotaRecargoRectificada()
        );

        nuevo.setCuotaTotal(
                origen.getCuotaTotal()
        );

        nuevo.setImporteTotal(
                origen.getImporteTotal()
        );

        /*
         * El origen de la subsanacion no tiene
         * por que coincidir con el ultimo registro
         * de la cadena fiscal de la empresa.
         */
        nuevo.setRegistroAnterior(
                anterior
        );

        nuevo.setHuellaAnterior(
                huellaAnterior
        );

        nuevo.setFechaHoraGeneracion(
                huellaVerifactuService
                        .formatearFechaHora(
                                fechaHoraGeneracion
                        )
        );

        nuevo.setHuella(
                huella
        );

        nuevo.setIdVersionAeat(
                origen.getIdVersionAeat()
        );

        nuevo.setNombreRazonEmisor(
                origen.getNombreRazonEmisor()
        );

        nuevo.setDescripcionOperacion(
                origen.getDescripcionOperacion()
        );

        nuevo.setDestinatarioNombre(
                origen.getDestinatarioNombre()
        );

        nuevo.setDestinatarioNif(
                origen.getDestinatarioNif()
        );

        nuevo.setDestinatarioCodigoPais(
                origen.getDestinatarioCodigoPais()
        );

        nuevo.setDestinatarioTipoIdentificacion(
                origen.getDestinatarioTipoIdentificacion()
        );

        nuevo.setDestinatarioIdOtro(
                origen.getDestinatarioIdOtro()
        );

        nuevo.setTipoHuella(
                origen.getTipoHuella()
        );

        nuevo.setSistemaNombreRazon(
                origen.getSistemaNombreRazon()
        );

        nuevo.setSistemaNif(
                origen.getSistemaNif()
        );

        nuevo.setSistemaNombre(
                origen.getSistemaNombre()
        );

        nuevo.setSistemaId(
                origen.getSistemaId()
        );

        nuevo.setSistemaVersion(
                origen.getSistemaVersion()
        );

        nuevo.setSistemaNumeroInstalacion(
                origen.getSistemaNumeroInstalacion()
        );

        nuevo.setSistemaSoloVerifactu(
                origen.getSistemaSoloVerifactu()
        );

        nuevo.setSistemaMultiOt(
                origen.getSistemaMultiOt()
        );

        nuevo.setSistemaMultiplesOt(
                origen.getSistemaMultiplesOt()
        );

        for (
                RegistroFacturacionDesglose original :
                origen.getDesgloses()
        ) {

            RegistroFacturacionDesglose copia =
                    new RegistroFacturacionDesglose();

            copia.setOrden(
                    original.getOrden()
            );

            copia.setImpuesto(
                    original.getImpuesto()
            );

            copia.setClaveRegimen(
                    original.getClaveRegimen()
            );

            copia.setCalificacionOperacion(
                    original.getCalificacionOperacion()
            );

            copia.setOperacionExenta(
                    original.getOperacionExenta()
            );

            copia.setTipoImpositivo(
                    original.getTipoImpositivo()
            );

            copia.setBaseImponibleOImporteNoSujeto(
                    original
                            .getBaseImponibleOImporteNoSujeto()
            );

            copia.setBaseImponibleACoste(
                    original.getBaseImponibleACoste()
            );

            copia.setCuotaRepercutida(
                    original.getCuotaRepercutida()
            );

            copia.setTipoRecargoEquivalencia(
                    original.getTipoRecargoEquivalencia()
            );

            copia.setCuotaRecargoEquivalencia(
                    original.getCuotaRecargoEquivalencia()
            );

            nuevo.addDesglose(
                    copia
            );
        }

        for (
                RegistroFacturacionRectificada original :
                origen.getFacturasRectificadas()
        ) {

            RegistroFacturacionRectificada copia =
                    new RegistroFacturacionRectificada();

            copia.setFacturaRectificadaId(
                    original.getFacturaRectificadaId()
            );

            copia.setOrden(
                    original.getOrden()
            );

            copia.setNifEmisor(
                    original.getNifEmisor()
            );

            copia.setNumSerieFactura(
                    original.getNumSerieFactura()
            );

            copia.setFechaExpedicion(
                    original.getFechaExpedicion()
            );

            nuevo.addFacturaRectificada(
                    copia
            );
        }

        for (
                RegistroFacturacionSustituida original :
                origen.getFacturasSustituidas()
        ) {

            RegistroFacturacionSustituida copia =
                    new RegistroFacturacionSustituida();

            copia.setFacturaSustituidaId(
                    original.getFacturaSustituidaId()
            );

            copia.setOrden(
                    original.getOrden()
            );

            copia.setNifEmisor(
                    original.getNifEmisor()
            );

            copia.setNumSerieFactura(
                    original.getNumSerieFactura()
            );

            copia.setFechaExpedicion(
                    original.getFechaExpedicion()
            );

            nuevo.addFacturaSustituida(
                    copia
            );
        }

        nuevo.setEstadoEnvio(
                EstadoEnvioRegistro.PENDIENTE
        );

        return registroRepository
                .saveAndFlush(
                        nuevo
                );
    }
}