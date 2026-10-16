package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaPdfTratamientoFiscalTest {

    @Mock
    private FacturaService facturaService;

    @Mock
    private FacturaRepository facturaRepository;

    @Mock
    private QrFacturaService qrFacturaService;

    private FacturaPdfService service;

    @BeforeEach
    void setUp() {

        service =
                new FacturaPdfService(
                        facturaService,
                        facturaRepository,
                        qrFacturaService
                );
    }

    @Test
    void pdfMuestraTratamientoFiscalDeCadaLinea()
            throws Exception {

        when(
                facturaService.obtener(
                        1L,
                        100L
                )
        ).thenReturn(
                respuesta()
        );

        when(
                facturaRepository.findByIdAndEmpresa_Id(
                        100L,
                        1L
                )
        ).thenReturn(
                Optional.of(
                        facturaPersistida()
                )
        );

        when(
                qrFacturaService.generarPng(
                        1L,
                        100L
                )
        ).thenReturn(
                crearPng()
        );

        String texto =
                extraerTextoPdf(
                        service.generar(
                                1L,
                                100L
                        )
                );

        assertTrue(
                texto.contains(
                        "IGIC 7%"
                ),
                texto
        );

        assertTrue(
                texto.contains(
                        "IGIC 0% - Exenta E1"
                ),
                texto
        );

        assertTrue(
                texto.contains(
                        "IGIC 0% - No sujeta N2"
                ),
                texto
        );

        assertTrue(
                texto.contains(
                        "IGIC 0% - Inversion sujeto pasivo S2"
                ),
                texto
        );
    }

    private FacturaResponse respuesta() {

        return new FacturaResponse(
                100L,
                1L,
                10L,
                20L,
                "F2026",

                EstadoFactura.EMITIDA,
                17L,
                LocalDate.of(
                        2026,
                        10,
                        16
                ),

                "Factura con tratamientos fiscales",

                new BigDecimal("400.00"),
                new BigDecimal("7.00"),
                new BigDecimal("407.00"),

                "12345678Z",
                "Cliente de Prueba",
                "Calle Cliente 1",
                "38001",
                "Santa Cruz de Tenerife",
                "Santa Cruz de Tenerife",
                "ES",

                Instant.parse(
                        "2026-10-16T08:00:00Z"
                ),
                Instant.parse(
                        "2026-10-16T08:01:00Z"
                ),
                Instant.parse(
                        "2026-10-16T08:02:00Z"
                ),

                null,
                null,

                List.of(
                        linea(
                                1L,
                                "Operacion ordinaria",
                                TratamientoFiscal.S1,
                                "7.00",
                                "7.00",
                                "107.00",
                                1
                        ),
                        linea(
                                2L,
                                "Operacion exenta",
                                TratamientoFiscal.E1,
                                "0.00",
                                "0.00",
                                "100.00",
                                2
                        ),
                        linea(
                                3L,
                                "Operacion no sujeta",
                                TratamientoFiscal.N2,
                                "0.00",
                                "0.00",
                                "100.00",
                                3
                        ),
                        linea(
                                4L,
                                "Inversion sujeto pasivo",
                                TratamientoFiscal.S2,
                                "0.00",
                                "0.00",
                                "100.00",
                                4
                        )
                )
        );
    }

    private FacturaLineaResponse linea(
            Long id,
            String descripcion,
            TratamientoFiscal tratamientoFiscal,
            String porcentaje,
            String cuota,
            String total,
            int orden) {

        return new FacturaLineaResponse(
                id,
                id,
                descripcion,
                BigDecimal.ONE,
                new BigDecimal("100.00"),
                1,
                TipoImpuesto.IGIC,
                tratamientoFiscal,
                "01",
                new BigDecimal(porcentaje),
                new BigDecimal("100.00"),
                new BigDecimal(cuota),
                new BigDecimal(total),
                orden
        );
    }

    private Factura facturaPersistida() {

        Factura factura =
                new Factura();

        factura.setEmpresaNif(
                "B12345678"
        );

        factura.setEmpresaRazonSocial(
                "Empresa Historica SL"
        );

        factura.setEmpresaNombreComercial(
                "Gombeth Factura"
        );

        factura.setEmpresaDireccion(
                "Calle Historica 1"
        );

        factura.setEmpresaCodigoPostal(
                "38001"
        );

        factura.setEmpresaMunicipio(
                "Santa Cruz de Tenerife"
        );

        factura.setEmpresaProvincia(
                "Santa Cruz de Tenerife"
        );

        factura.setEmpresaCodigoPais(
                "ES"
        );

        return factura;
    }

    private String extraerTextoPdf(
            byte[] pdf)
            throws Exception {

        PdfReader reader =
                new PdfReader(
                        pdf
                );

        try {

            PdfTextExtractor extractor =
                    new PdfTextExtractor(
                            reader
                    );

            StringBuilder texto =
                    new StringBuilder();

            for (int pagina = 1;
                 pagina <= reader.getNumberOfPages();
                 pagina++) {

                texto.append(
                        extractor.getTextFromPage(
                                pagina
                        )
                ).append(' ');
            }

            return texto
                    .toString()
                    .replaceAll(
                            "\\s+",
                            " "
                    )
                    .trim();

        } finally {

            reader.close();
        }
    }

    private byte[] crearPng()
            throws Exception {

        BufferedImage imagen =
                new BufferedImage(
                        100,
                        100,
                        BufferedImage.TYPE_INT_RGB
                );

        for (int y = 0;
             y < imagen.getHeight();
             y++) {

            for (int x = 0;
                 x < imagen.getWidth();
                 x++) {

                imagen.setRGB(
                        x,
                        y,
                        ((x / 10) + (y / 10)) % 2 == 0
                                ? 0xFF000000
                                : 0xFFFFFFFF
                );
            }
        }

        ByteArrayOutputStream salida =
                new ByteArrayOutputStream();

        ImageIO.write(
                imagen,
                "PNG",
                salida
        );

        return salida.toByteArray();
    }
}
