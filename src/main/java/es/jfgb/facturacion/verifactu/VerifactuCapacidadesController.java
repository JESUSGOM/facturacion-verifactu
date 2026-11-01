package es.jfgb.facturacion.verifactu;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Expone al frontend las capacidades VERI*FACTU efectivas.
 *
 * La consulta es exclusivamente local.
 * No toca la base de datos y no realiza ninguna llamada a AEAT.
 */
@RestController
@RequestMapping("/api/verifactu/capacidades")
public class VerifactuCapacidadesController {

    private final boolean envioHabilitado;

    public VerifactuCapacidadesController(
            @Value("${verifactu.envio-habilitado:false}")
            boolean envioHabilitado) {

        this.envioHabilitado =
                envioHabilitado;
    }

    @GetMapping
    public VerifactuCapacidadesResponse obtener() {

        return new VerifactuCapacidadesResponse(
                envioHabilitado
        );
    }
}