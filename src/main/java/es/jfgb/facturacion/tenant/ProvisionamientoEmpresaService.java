package es.jfgb.facturacion.tenant;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.EmpresaRequest;
import es.jfgb.facturacion.empresa.EmpresaResponse;
import es.jfgb.facturacion.empresa.EmpresaService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Crea la primera empresa de una instalacion
 * y la vincula atomicamente a esa instalacion.
 */
@Service
public class ProvisionamientoEmpresaService {

    private final InstalacionRepository
            instalacionRepository;

    private final EmpresaRepository
            empresaRepository;

    private final EmpresaService
            empresaService;

    public ProvisionamientoEmpresaService(
            InstalacionRepository instalacionRepository,
            EmpresaRepository empresaRepository,
            EmpresaService empresaService) {

        this.instalacionRepository =
                instalacionRepository;

        this.empresaRepository =
                empresaRepository;

        this.empresaService =
                empresaService;
    }

    @Transactional
    public EmpresaResponse crearYAsociar(
            InstalacionIdentidad identidad,
            EmpresaRequest request) {

        if (identidad == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instalacion no autorizada"
            );
        }

        if (identidad.empresaId() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La instalacion ya tiene "
                            + "una empresa asociada"
            );
        }

        Instalacion instalacion =
                instalacionRepository
                        .findActivaConBloqueoPorUuid(
                                identidad.uuid()
                        )
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.UNAUTHORIZED,
                                                "Instalacion no autorizada"
                                        )
                        );

        /*
         * Se vuelve a comprobar dentro de la transaccion
         * y con bloqueo de fila.
         *
         * Evita que dos peticiones simultaneas creen
         * dos empresas para una misma instalacion.
         */
        if (instalacion.getEmpresa() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La instalacion ya tiene "
                            + "una empresa asociada"
            );
        }

        EmpresaResponse creada =
                empresaService.crear(
                        request
                );

        Empresa empresa =
                empresaRepository
                        .findById(
                                creada.id()
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "La empresa recien creada "
                                                        + "no se ha encontrado"
                                        )
                        );

        instalacion.setEmpresa(
                empresa
        );

        instalacionRepository
                .saveAndFlush(
                        instalacion
                );

        return creada;
    }
}