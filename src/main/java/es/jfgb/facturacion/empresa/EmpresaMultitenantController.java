package es.jfgb.facturacion.empresa;

import es.jfgb.facturacion.tenant.InstalacionAutenticacionFilter;
import es.jfgb.facturacion.tenant.InstalacionEmpresaGuard;
import es.jfgb.facturacion.tenant.InstalacionIdentidad;
import es.jfgb.facturacion.tenant.ProvisionamientoEmpresaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API de empresas del backend central multicliente.
 *
 * Nunca lista empresas globalmente.
 */
@RestController
@Profile("multitenant-central")
@RequestMapping("/api/empresas")
public class EmpresaMultitenantController {

    private final EmpresaService
            empresaService;

    private final InstalacionEmpresaGuard
            empresaGuard;

    private final ProvisionamientoEmpresaService
            provisionamientoEmpresaService;

    public EmpresaMultitenantController(
            EmpresaService empresaService,
            InstalacionEmpresaGuard empresaGuard,
            ProvisionamientoEmpresaService
                    provisionamientoEmpresaService) {

        this.empresaService =
                empresaService;

        this.empresaGuard =
                empresaGuard;

        this.provisionamientoEmpresaService =
                provisionamientoEmpresaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmpresaResponse crear(
            HttpServletRequest httpRequest,
            @Valid @RequestBody
            EmpresaRequest request) {

        InstalacionIdentidad identidad =
                InstalacionAutenticacionFilter
                        .identidad(
                                httpRequest
                        );

        return provisionamientoEmpresaService
                .crearYAsociar(
                        identidad,
                        request
                );
    }

    @GetMapping
    public List<EmpresaResponse> listar(
            HttpServletRequest httpRequest) {

        InstalacionIdentidad identidad =
                InstalacionAutenticacionFilter
                        .identidad(
                                httpRequest
                        );

        /*
         * Instalacion recien provisionada:
         *
         * Angular recibe [] y abre automaticamente
         * el alta de primera empresa.
         */
        if (identidad.empresaId() == null) {
            return List.of();
        }

        return List.of(
                empresaService.obtener(
                        identidad.empresaId()
                )
        );
    }

    @GetMapping("/{id}")
    public EmpresaResponse obtener(
            HttpServletRequest httpRequest,
            @PathVariable Long id) {

        Long empresaId =
                empresaGuard.validarEmpresa(
                        InstalacionAutenticacionFilter
                                .identidad(
                                        httpRequest
                                ),
                        id
                );

        return empresaService.obtener(
                empresaId
        );
    }

    @PutMapping("/{id}")
    public EmpresaResponse modificar(
            HttpServletRequest httpRequest,
            @PathVariable Long id,
            @Valid @RequestBody
            EmpresaRequest request) {

        Long empresaId =
                empresaGuard.validarEmpresa(
                        InstalacionAutenticacionFilter
                                .identidad(
                                        httpRequest
                                ),
                        id
                );

        return empresaService.modificar(
                empresaId,
                request
        );
    }

    @PatchMapping("/{id}/activo")
    public EmpresaResponse cambiarActivo(
            HttpServletRequest httpRequest,
            @PathVariable Long id,
            @RequestParam("activo")
            boolean activo) {

        Long empresaId =
                empresaGuard.validarEmpresa(
                        InstalacionAutenticacionFilter
                                .identidad(
                                        httpRequest
                                ),
                        id
                );

        return empresaService.cambiarActiva(
                empresaId,
                activo
        );
    }
}