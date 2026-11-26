package es.jfgb.facturacion.verifactu;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
        "/api/empresas/{empresaId}/registros-facturacion"
)
public class SubsanacionVerifactuController {

    private final SubsanacionVerifactuService
            subsanacionService;

    private final RegistroFacturacionService
            registroService;

    public SubsanacionVerifactuController(
            SubsanacionVerifactuService subsanacionService,
            RegistroFacturacionService registroService) {

        this.subsanacionService =
                subsanacionService;

        this.registroService =
                registroService;
    }

    @PostMapping(
            "/{registroId}/subsanacion"
    )
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroFacturacionResponse crear(
            @PathVariable Long empresaId,
            @PathVariable Long registroId) {

        RegistroFacturacion creado =
                subsanacionService.crear(
                        empresaId,
                        registroId
                );

        return registroService.obtener(
                empresaId,
                creado.getId()
        );
    }
}