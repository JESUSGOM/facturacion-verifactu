package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.verifactu.guard.VerifactuBdSnapshotSupport;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(
        properties = {
                "verifactu.envio-habilitado=false",
                "verifactu.consulta-habilitada=false",
                "spring.flyway.clean-disabled=true"
        }
)
class AaaVerifactuBdBaselineIT {

    private static final Path SNAPSHOT =
            Path.of(
                    "target",
                    "verifactu-bd-baseline.txt"
            );

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void capturaEstadoInicialDeLaBdReal()
            throws Exception {

        String snapshot =
                VerifactuBdSnapshotSupport.crearSnapshot(
                        jdbcTemplate
                );

        assertFalse(
                snapshot.isBlank(),
                "El snapshot inicial no puede estar vacío"
        );

        Files.writeString(
                SNAPSHOT,
                snapshot,
                StandardCharsets.UTF_8
        );

        System.out.println(
                "VERIFACTU_BD_BASELINE_OK=true"
        );

        System.out.println(
                "VERIFACTU_BD_BASELINE_SOLO_LECTURA_MYSQL=true"
        );

        System.out.println(
                "VERIFACTU_BD_BASELINE_AEAT=false"
        );
    }
}