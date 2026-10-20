package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.verifactu.guard.VerifactuBdSnapshotSupport;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        properties = {
                "verifactu.envio-habilitado=false",
                "verifactu.consulta-habilitada=false",
                "spring.flyway.clean-disabled=true"
        }
)
class ZzzVerifactuBdSinCambiosIT {

    private static final Path SNAPSHOT =
            Path.of(
                    "target",
                    "verifactu-bd-baseline.txt"
            );

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void bdQuedaConElMismoContenidoQueAntesDeLosIT()
            throws Exception {

        assertTrue(
                Files.exists(
                        SNAPSHOT
                ),
                "No existe el snapshot inicial de BD"
        );

        String antes =
                Files.readString(
                        SNAPSHOT,
                        StandardCharsets.UTF_8
                );

        String despues =
                VerifactuBdSnapshotSupport.crearSnapshot(
                        jdbcTemplate
                );

        if (!antes.equals(despues)) {

            Map<String, String> mapaAntes =
                    convertir(
                            antes
                    );

            Map<String, String> mapaDespues =
                    convertir(
                            despues
                    );

            System.out.println(
                    "VERIFACTU_BD_CAMBIOS_DETECTADOS=true"
            );

            for (
                    String tabla :
                    mapaAntes.keySet()
            ) {

                String valorAntes =
                        mapaAntes.get(
                                tabla
                        );

                String valorDespues =
                        mapaDespues.get(
                                tabla
                        );

                if (
                        !java.util.Objects.equals(
                                valorAntes,
                                valorDespues
                        )
                ) {

                    System.out.println(
                            "VERIFACTU_BD_TABLA_CAMBIADA="
                                    + tabla
                    );

                    System.out.println(
                            "  ANTES="
                                    + valorAntes
                    );

                    System.out.println(
                            "  DESPUES="
                                    + valorDespues
                    );
                }
            }

            for (
                    String tabla :
                    mapaDespues.keySet()
            ) {

                if (
                        !mapaAntes.containsKey(
                                tabla
                        )
                ) {

                    System.out.println(
                            "VERIFACTU_BD_TABLA_NUEVA="
                                    + tabla
                    );
                }
            }
        }

        assertEquals(
                antes,
                despues,
                "La BD real no ha quedado igual que antes de los tests de integración"
        );

        System.out.println(
                "VERIFACTU_BD_INVARIANTE=true"
        );

        System.out.println(
                "VERIFACTU_BD_FILAS_FUNCIONALES_SIN_CAMBIOS=true"
        );

        System.out.println(
                "VERIFACTU_BD_GUARDIA_SOLO_LECTURA=true"
        );

        System.out.println(
                "VERIFACTU_BD_GUARDIA_AEAT=false"
        );
    }

    private static Map<String, String> convertir(
            String snapshot) {

        Map<String, String> resultado =
                new LinkedHashMap<>();

        for (
                String linea :
                snapshot.split(
                        "\\R"
                )
        ) {

            if (linea.isBlank()) {
                continue;
            }

            int separador =
                    linea.indexOf(
                            '|'
                    );

            if (separador <= 0) {
                continue;
            }

            resultado.put(
                    linea.substring(
                            0,
                            separador
                    ),
                    linea.substring(
                            separador + 1
                    )
            );
        }

        return resultado;
    }
}