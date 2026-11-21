package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.empresa.TratamientoFiscal;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

@Service
public class FacturaPdfService {

    /*
     * La especificacion AEAT permite un QR
     * entre 30 y 40 mm.
     *
     * Elegimos 35 mm.
     */
    private static final float TAMANO_QR_MM =
            35.0f;

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern(
                    "dd/MM/uuuu"
            );

    private final FacturaService facturaService;

    private final FacturaRepository facturaRepository;

    private final QrFacturaService qrFacturaService;

    public FacturaPdfService(
            FacturaService facturaService,
            FacturaRepository facturaRepository,
            QrFacturaService qrFacturaService) {

        this.facturaService =
                facturaService;

        this.facturaRepository =
                facturaRepository;

        this.qrFacturaService =
                qrFacturaService;
    }

    public byte[] generar(
            Long empresaId,
            Long facturaId) {

        FacturaResponse factura =
                facturaService.obtener(
                        empresaId,
                        facturaId
                );

        /*
         * Una factura en borrador no tiene todavia
         * identidad fiscal definitiva ni registro
         * VERI*FACTU.
         */
        /*
         * El PDF definitivo puede consultarse tanto
         * mientras la factura esta EMITIDA como despues
         * de haberse generado su anulacion.
         *
         * No alteramos el documento historico por el
         * hecho de que posteriormente exista un registro
         * VERI*FACTU de ANULACION.
         */
        if (factura.estado()
                == EstadoFactura.BORRADOR) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puede generarse el PDF definitivo "
                            + "de una factura en borrador"
            );
        }
        Factura facturaPersistida =
                facturaRepository
                        .findByIdAndEmpresa_Id(
                                facturaId,
                                empresaId
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Factura no encontrada"
                                ));

        validarSnapshotEmisor(
                facturaPersistida
        );

        byte[] qrPng =
                qrFacturaService.generarPng(
                        empresaId,
                        facturaId
                );

        try {

            ByteArrayOutputStream salida =
                    new ByteArrayOutputStream();

            Document documento =
                    new Document(
                            PageSize.A4,
                            mm(15),
                            mm(15),
                            mm(12),
                            mm(15)
                    );

            PdfWriter.getInstance(
                    documento,
                    salida
            );

            documento.addTitle(
                    construirNumeroFactura(
                            factura
                    )
            );

            documento.addAuthor(
                    valor(
                            facturaPersistida.getEmpresaRazonSocial()
                    )
            );

            documento.addSubject(
                    esRectificativa(
                            factura
                    )
                            ? "Factura rectificativa"
                            : "Factura"
            );

            documento.open();

            /*
             * =================================================
             * QR TRIBUTARIO
             *
             * Debe aparecer al principio y una sola vez,
             * en la primera pagina.
             * =================================================
             */

            agregarQr(
                    documento,
                    qrPng,
                    false
            );

            /*
             * =================================================
             * CABECERA DE FACTURA
             * =================================================
             */

            agregarCabecera(
                    documento,
                    facturaPersistida,
                    factura
            );
            agregarDatosRectificacion(
                    documento,
                    factura
            );

            /*
             * =================================================
             * EMISOR / DESTINATARIO
             * =================================================
             */

            agregarDatosFiscales(
                    documento,
                    facturaPersistida,
                    factura
            );

            /*
             * =================================================
             * LINEAS
             * =================================================
             */

            agregarLineas(
                    documento,
                    factura
            );

            /*
             * =================================================
             * TOTALES
             * =================================================
             */

            agregarTotales(
                    documento,
                    factura
            );

            /*
             * =================================================
             * OBSERVACIONES
             * =================================================
             */

            agregarObservaciones(
                    documento,
                    factura
            );

            documento.close();

            byte[] pdf =
                    salida.toByteArray();

            if (pdf.length == 0) {

                throw new IllegalStateException(
                        "El PDF generado esta vacio"
                );
            }

            return pdf;

        } catch (ResponseStatusException e) {

            throw e;

        } catch (Exception e) {

            throw new IllegalStateException(
                    "No se pudo generar el PDF de la factura",
                    e
            );
        }
    }

    /**
     * Genera una representacion PDF optimizada para
     * impresoras termicas de 80 mm.
     *
     * Reutiliza exactamente la identidad fiscal historica,
     * las lineas y el QR del documento definitivo.
     *
     * Esta operacion es exclusivamente de lectura.
     * No crea registros VERI*FACTU y no realiza envios AEAT.
     */
    public byte[] generarTicket(
            Long empresaId,
            Long facturaId) {

        FacturaResponse factura =
                facturaService.obtener(
                        empresaId,
                        facturaId
                );

        /*
         * Un borrador todavia no tiene identidad fiscal
         * definitiva ni registro VERI*FACTU de alta.
         */
        if (factura.estado()
                == EstadoFactura.BORRADOR) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puede generarse el ticket definitivo "
                            + "de una factura en borrador"
            );
        }

        Factura facturaPersistida =
                facturaRepository
                        .findByIdAndEmpresa_Id(
                                facturaId,
                                empresaId
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Factura no encontrada"
                                ));

        /*
         * Mantener el mismo criterio que el PDF A4:
         * el documento se genera con el snapshot historico
         * del emisor conservado al emitir.
         */
        validarSnapshotEmisor(
                facturaPersistida
        );

        /*
         * El QR procede del registro VERI*FACTU ALTA ya
         * existente. Generarlo no envia nada a AEAT.
         */
        byte[] qrPng =
                qrFacturaService.generarPng(
                        empresaId,
                        facturaId
                );

        try {

            ByteArrayOutputStream salida =
                    new ByteArrayOutputStream();

            int numeroLineas =
                    factura.lineas() == null
                            ? 0
                            : factura.lineas().size();

            int numeroRectificadas =
                    factura.facturasRectificadas() == null
                            ? 0
                            : factura.facturasRectificadas().size();

            int numeroSustituidas =
                    factura.facturasSustituidas() == null
                            ? 0
                            : factura.facturasSustituidas().size();

            /*
             * Papel continuo de 80 mm.
             *
             * La altura se dimensiona segun los bloques
             * realmente presentes en la factura:
             *
             * - cuerpo basico + detalle de lineas
             * - destinatario cuando corresponde
             * - datos de rectificacion
             * - facturas sustituidas F3
             * - observaciones
             *
             * Se evita asi dividir artificialmente un ticket
             * termico por utilizar una altura fija.
             */
            float altoMm =
                    180.0f
                            + (
                            Math.max(
                                    numeroLineas,
                                    1
                            )
                            * 14.0f
                    );

            if (!esSinDestinatario(factura)) {

                altoMm +=
                        55.0f;
            }

            if (esRectificativa(factura)) {

                altoMm +=
                        45.0f
                                + (
                                Math.max(
                                        numeroRectificadas,
                                        1
                                )
                                * 12.0f
                        );
            }

            if (factura.tipoFactura()
                    == TipoFactura.F3) {

                altoMm +=
                        45.0f
                                + (
                                Math.max(
                                        numeroSustituidas,
                                        1
                                )
                                * 12.0f
                        );
            }

            if (factura.observaciones() != null
                    && !factura.observaciones().isBlank()) {

                altoMm +=
                        25.0f;
            }

            altoMm =
                    Math.min(
                            altoMm,
                            1200.0f
                    );

            Rectangle formatoTicket =
                    new Rectangle(
                            mm(80),
                            mm(altoMm)
                    );

            Document documento =
                    new Document(
                            formatoTicket,
                            mm(4),
                            mm(4),
                            mm(4),
                            mm(5)
                    );

            PdfWriter.getInstance(
                    documento,
                    salida
            );

            documento.addTitle(
                    construirNumeroFactura(
                            factura
                    )
            );

            documento.addAuthor(
                    valor(
                            facturaPersistida
                                    .getEmpresaRazonSocial()
                    )
            );

            documento.addSubject(
                    "Ticket factura VERI*FACTU"
            );

            documento.open();

            /*
             * El QR permanece al principio del documento,
             * igual que en la factura PDF A4.
             */
            agregarQr(
                    documento,
                    qrPng,
                    true
            );

            /*
             * Reutilizamos los bloques fiscales ya
             * contrastados del PDF definitivo.
             *
             * De este modo no existe una segunda logica
             * para calcular importes, fiscalidad o datos
             * historicos.
             */
            agregarCabeceraTicket(
                    documento,
                    facturaPersistida,
                    factura
            );

            agregarDatosRectificacion(
                    documento,
                    factura
            );

            agregarFacturasSustituidasTicket(
                    documento,
                    factura
            );

            agregarDatosFiscales(
                    documento,
                    facturaPersistida,
                    factura
            );

            agregarLineasTicket(
                    documento,
                    factura
            );

            agregarTotalesTicket(
                    documento,
                    factura
            );

            agregarObservaciones(
                    documento,
                    factura
            );

            documento.close();

            byte[] pdf =
                    salida.toByteArray();

            if (pdf.length == 0) {

                throw new IllegalStateException(
                        "El ticket PDF generado esta vacio"
                );
            }

            return pdf;

        } catch (ResponseStatusException e) {

            throw e;

        } catch (Exception e) {

            throw new IllegalStateException(
                    "No se pudo generar el ticket PDF "
                            + "de la factura",
                    e
            );
        }
    }

    /**
     * Cabecera especifica para papel termico de 80 mm.
     *
     * Evita la composicion en dos columnas del PDF A4,
     * que resulta demasiado estrecha en una impresora TPV.
     */
    /**
     * Muestra en el ticket F3 las facturas simplificadas
     * sustituidas utilizando exclusivamente el snapshot
     * persistido de la factura emitida.
     */
    private void agregarFacturasSustituidasTicket(
            Document documento,
            FacturaResponse factura)
            throws Exception {

        if (factura.tipoFactura() != TipoFactura.F3
                || factura.facturasSustituidas() == null
                || factura.facturasSustituidas().isEmpty()) {

            return;
        }

        Font titulo =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.BOLD
                );

        Font normal =
                new Font(
                        Font.HELVETICA,
                        8,
                        Font.NORMAL
                );

        Paragraph encabezado =
                new Paragraph(
                        "Facturas sustituidas:",
                        titulo
                );

        encabezado.setSpacingBefore(
                mm(2)
        );

        encabezado.setSpacingAfter(
                mm(1)
        );

        documento.add(
                encabezado
        );

        for (FacturaSustituidaResponse sustituida
                : factura.facturasSustituidas()) {

            String numeroFactura =
                    valor(
                            sustituida.serieCodigo()
                    )
                            + "-"
                            + (
                            sustituida.numero() == null
                                    ? "-"
                                    : sustituida.numero()
                    );

            String fecha =
                    sustituida.fechaExpedicion() == null
                            ? "-"
                            : FORMATO_FECHA.format(
                                    sustituida.fechaExpedicion()
                            );

            Paragraph identificacion =
                    new Paragraph(
                            numeroFactura
                                    + " | Fecha: "
                                    + fecha,
                            normal
                    );

            identificacion.setSpacingAfter(
                    mm(0.5f)
            );

            documento.add(
                    identificacion
            );

            Paragraph importes =
                    new Paragraph(
                            "Base original: "
                                    + importe(
                                    sustituida.baseImponible()
                            )
                                    + " | Cuota: "
                                    + importe(
                                    sustituida.cuotaImpuesto()
                            )
                                    + " | Total: "
                                    + importe(
                                    sustituida.total()
                            ),
                            normal
                    );

            importes.setSpacingAfter(
                    mm(2)
            );

            documento.add(
                    importes
            );
        }
    }
    private void agregarCabeceraTicket(
            Document documento,
            Factura facturaPersistida,
            FacturaResponse factura)
            throws Exception {

        Font fuenteEmpresa =
                new Font(
                        Font.HELVETICA,
                        13,
                        Font.BOLD
                );

        Font fuenteComercial =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.NORMAL
                );

        Font fuenteTitulo =
                new Font(
                        Font.HELVETICA,
                        12,
                        Font.BOLD
                );

        Font fuenteNumero =
                new Font(
                        Font.HELVETICA,
                        10,
                        Font.BOLD
                );

        Font fuenteNormal =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.NORMAL
                );


        Paragraph empresa =
                new Paragraph(
                        valor(
                                facturaPersistida
                                        .getEmpresaRazonSocial()
                        ),
                        fuenteEmpresa
                );

        empresa.setAlignment(
                Element.ALIGN_CENTER
        );

        empresa.setSpacingAfter(
                mm(1)
        );

        documento.add(
                empresa
        );


        String nombreComercial =
                valorOpcional(
                        facturaPersistida
                                .getEmpresaNombreComercial()
                );

        if (!nombreComercial.isBlank()) {

            Paragraph comercial =
                    new Paragraph(
                            nombreComercial,
                            fuenteComercial
                    );

            comercial.setAlignment(
                    Element.ALIGN_CENTER
            );

            comercial.setSpacingAfter(
                    mm(2)
            );

            documento.add(
                    comercial
            );
        }


        String textoTitulo;

        if (esRectificativa(factura)) {

            textoTitulo =
                    "FACTURA RECTIFICATIVA";

        } else if (esSimplificada(factura)) {

            textoTitulo =
                    "FACTURA SIMPLIFICADA";

        } else {

            textoTitulo =
                    "FACTURA";
        }


        Paragraph titulo =
                new Paragraph(
                        textoTitulo,
                        fuenteTitulo
                );

        titulo.setAlignment(
                Element.ALIGN_CENTER
        );

        titulo.setSpacingBefore(
                mm(1)
        );

        documento.add(
                titulo
        );


        Paragraph numeroFactura =
                new Paragraph(
                        construirNumeroFactura(
                                factura
                        ),
                        fuenteNumero
                );

        numeroFactura.setAlignment(
                Element.ALIGN_CENTER
        );

        numeroFactura.setSpacingBefore(
                mm(1)
        );

        documento.add(
                numeroFactura
        );


        Paragraph fecha =
                new Paragraph(
                        "Fecha: "
                                + FORMATO_FECHA.format(
                                factura.fechaExpedicion()
                        ),
                        fuenteNormal
                );

        fecha.setAlignment(
                Element.ALIGN_CENTER
        );

        fecha.setSpacingBefore(
                mm(1)
        );

        fecha.setSpacingAfter(
                mm(3)
        );

        documento.add(
                fecha
        );
    }


    /**
     * Detalle de productos optimizado para papel termico.
     *
     * Cada producto utiliza todo el ancho disponible.
     * Se muestran debajo cantidad, precio e impuesto,
     * dejando el total claramente alineado a la derecha.
     *
     * Los importes proceden del FacturaResponse persistido:
     * aqui no se recalcula fiscalidad.
     */
    private void agregarLineasTicket(
            Document documento,
            FacturaResponse factura)
            throws Exception {

        if (factura.lineas() == null
                || factura.lineas().isEmpty()) {

            return;
        }


        Font fuenteDescripcion =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.BOLD
                );

        Font fuenteDetalle =
                new Font(
                        Font.HELVETICA,
                        8,
                        Font.NORMAL
                );

        Font fuenteImporte =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.BOLD
                );

        Font fuenteSeparador =
                new Font(
                        Font.HELVETICA,
                        6,
                        Font.NORMAL
                );


        Paragraph cabecera =
                new Paragraph(
                        "DETALLE",
                        new Font(
                                Font.HELVETICA,
                                9,
                                Font.BOLD
                        )
                );

        cabecera.setSpacingBefore(
                mm(1)
        );

        cabecera.setSpacingAfter(
                mm(1)
        );

        documento.add(
                cabecera
        );


        for (FacturaLineaResponse linea
                : factura.lineas()) {

            Paragraph descripcion =
                    new Paragraph(
                            valor(
                                    linea.descripcion()
                            ),
                            fuenteDescripcion
                    );

            descripcion.setSpacingBefore(
                    mm(1)
            );

            descripcion.setSpacingAfter(
                    mm(0.5f)
            );

            documento.add(
                    descripcion
            );


            PdfPTable detalle =
                    new PdfPTable(
                            new float[]{
                                    72,
                                    28
                            }
                    );

            detalle.setWidthPercentage(
                    100
            );


            String textoDetalle =
                    numero(
                            linea.cantidad()
                    )
                            + " x "
                            + importe(
                            linea.precioUnitario()
                    )
                            + " | "
                            + descripcionImpuestoLinea(
                            linea
                    );


            PdfPCell celdaDetalle =
                    new PdfPCell(
                            new Phrase(
                                    textoDetalle,
                                    fuenteDetalle
                            )
                    );

            celdaDetalle.setBorder(
                    Rectangle.NO_BORDER
            );

            celdaDetalle.setPadding(
                    0
            );

            celdaDetalle.setHorizontalAlignment(
                    Element.ALIGN_LEFT
            );


            PdfPCell celdaImporte =
                    new PdfPCell(
                            new Phrase(
                                    importe(
                                            linea.total()
                                    ),
                                    fuenteImporte
                            )
                    );

            celdaImporte.setBorder(
                    Rectangle.NO_BORDER
            );

            celdaImporte.setPadding(
                    0
            );

            celdaImporte.setHorizontalAlignment(
                    Element.ALIGN_RIGHT
            );


            detalle.addCell(
                    celdaDetalle
            );

            detalle.addCell(
                    celdaImporte
            );

            documento.add(
                    detalle
            );


            Paragraph separador =
                    new Paragraph(
                            "------------------------------------------------",
                            fuenteSeparador
                    );

            separador.setAlignment(
                    Element.ALIGN_CENTER
            );

            separador.setSpacingBefore(
                    mm(1)
            );

            separador.setSpacingAfter(
                    mm(1)
            );

            documento.add(
                    separador
            );
        }
    }


    /**
     * Totales compactos para papel termico de 80 mm.
     */
    private void agregarTotalesTicket(
            Document documento,
            FacturaResponse factura)
            throws Exception {

        Font fuenteNormal =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.NORMAL
                );

        Font fuenteTotal =
                new Font(
                        Font.HELVETICA,
                        12,
                        Font.BOLD
                );


        PdfPTable tabla =
                new PdfPTable(
                        new float[]{
                                62,
                                38
                        }
                );

        tabla.setWidthPercentage(
                100
        );

        tabla.setSpacingBefore(
                mm(1)
        );


        agregarFilaTotalTicket(
                tabla,
                "Base imponible",
                importe(
                        factura.baseImponible()
                ),
                fuenteNormal,
                false
        );


        agregarFilaTotalTicket(
                tabla,
                "Cuota impuesto",
                importe(
                        factura.cuotaImpuesto()
                ),
                fuenteNormal,
                false
        );


        BigDecimal recargoEquivalencia =
                calcularRecargoEquivalenciaTotal(
                        factura
                );

        if (recargoEquivalencia.signum() != 0) {

            agregarFilaTotalTicket(
                    tabla,
                    "Recargo equivalencia",
                    importe(
                            recargoEquivalencia
                    ),
                    fuenteNormal,
                    false
            );
        }


        agregarFilaTotalTicket(
                tabla,
                "TOTAL",
                importe(
                        factura.total()
                ),
                fuenteTotal,
                true
        );


        tabla.setSpacingAfter(
                mm(4)
        );

        documento.add(
                tabla
        );
    }


    private void agregarFilaTotalTicket(
            PdfPTable tabla,
            String etiqueta,
            String valor,
            Font fuente,
            boolean total) {

        PdfPCell izquierda =
                new PdfPCell(
                        new Phrase(
                                etiqueta,
                                fuente
                        )
                );

        izquierda.setBorder(
                Rectangle.NO_BORDER
        );

        izquierda.setHorizontalAlignment(
                Element.ALIGN_RIGHT
        );

        izquierda.setPadding(
                total
                        ? mm(2)
                        : mm(1)
        );


        PdfPCell derecha =
                new PdfPCell(
                        new Phrase(
                                valor,
                                fuente
                        )
                );

        derecha.setBorder(
                Rectangle.NO_BORDER
        );

        derecha.setHorizontalAlignment(
                Element.ALIGN_RIGHT
        );

        derecha.setPadding(
                total
                        ? mm(2)
                        : mm(1)
        );


        tabla.addCell(
                izquierda
        );

        tabla.addCell(
                derecha
        );
    }

    private void validarSnapshotEmisor(
            Factura factura) {

        if (factura.getEmpresaNif() == null
                || factura.getEmpresaNif().isBlank()) {

            throw new IllegalStateException(
                    "La factura emitida no contiene "
                            + "el NIF historico del emisor"
            );
        }

        if (factura.getEmpresaRazonSocial() == null
                || factura.getEmpresaRazonSocial().isBlank()) {

            throw new IllegalStateException(
                    "La factura emitida no contiene "
                            + "la razon social historica del emisor"
            );
        }
    }

    private void agregarQr(
            Document documento,
            byte[] qrPng,
            boolean mostrarEntornoPruebas)
            throws Exception {

        Font fuenteQr =
                new Font(
                        Font.HELVETICA,
                        10,
                        Font.BOLD
                );

        Paragraph tituloQr =
                new Paragraph(
                        "QR tributario:",
                        fuenteQr
                );

        tituloQr.setAlignment(
                Element.ALIGN_CENTER
        );

        tituloQr.setSpacingAfter(
                mm(1)
        );

        documento.add(
                tituloQr
        );

        Image qr =
                Image.getInstance(
                        qrPng
                );

        float tamano =
                mm(
                        TAMANO_QR_MM
                );

        qr.scaleAbsolute(
                tamano,
                tamano
        );

        qr.setAlignment(
                Element.ALIGN_CENTER
        );

        documento.add(
                qr
        );

        /*
         * La AEAT permite utilizar esta frase corta
         * en sistemas de emision de facturas
         * verificables.
         */
        Paragraph verifactu =
                new Paragraph(
                        "VERI*FACTU",
                        fuenteQr
                );

        verifactu.setAlignment(
                Element.ALIGN_CENTER
        );

        verifactu.setSpacingBefore(
                mm(1)
        );

        verifactu.setSpacingAfter(
                mm(5)
        );

        documento.add(
                verifactu
        );

        if (
                mostrarEntornoPruebas
                        && qrFacturaService.esEntornoPruebas()
        ) {

            Font fuentePruebas =
                    new Font(
                            Font.HELVETICA,
                            8,
                            Font.BOLD
                    );

            Paragraph entornoPruebas =
                    new Paragraph(
                            "ENTORNO DE PRUEBAS",
                            fuentePruebas
                    );

            entornoPruebas.setAlignment(
                    Element.ALIGN_CENTER
            );

            entornoPruebas.setSpacingAfter(
                    mm(4)
            );

            documento.add(
                    entornoPruebas
            );
        }
    }

    private void agregarCabecera(
            Document documento,
            Factura facturaPersistida,
            FacturaResponse factura)
            throws Exception {

        PdfPTable tabla =
                new PdfPTable(
                        new float[]{
                                60,
                                40
                        }
                );

        tabla.setWidthPercentage(
                100
        );

        tabla.setSpacingAfter(
                mm(5)
        );

        Font titulo =
                new Font(
                        Font.HELVETICA,
                        18,
                        Font.BOLD
                );

        Font normal =
                new Font(
                        Font.HELVETICA,
                        10,
                        Font.NORMAL
                );

        PdfPCell izquierda =
                new PdfPCell();

        izquierda.setBorder(
                Rectangle.NO_BORDER
        );

        izquierda.setPadding(
                0
        );

        Paragraph nombreEmpresa =
                new Paragraph(
                        valor(
                                facturaPersistida.getEmpresaRazonSocial()
                        ),
                        titulo
                );

        izquierda.addElement(
                nombreEmpresa
        );

        String nombreComercial =
                valorOpcional(
                        facturaPersistida.getEmpresaNombreComercial()
                );

        if (!nombreComercial.isBlank()) {

            izquierda.addElement(
                    new Paragraph(
                            nombreComercial,
                            normal
                    )
            );
        }

        tabla.addCell(
                izquierda
        );

        PdfPCell derecha =
                new PdfPCell();

        derecha.setBorder(
                Rectangle.NO_BORDER
        );

        derecha.setPadding(
                0
        );

        derecha.setHorizontalAlignment(
                Element.ALIGN_RIGHT
        );

        String textoTitulo;

        if (esRectificativa(
                factura
        )) {

            textoTitulo =
                    "FACTURA RECTIFICATIVA";

        } else if (esSimplificada(
                factura
        )) {

            textoTitulo =
                    "FACTURA SIMPLIFICADA";

        } else {

            textoTitulo =
                    "FACTURA";
        }

        Paragraph facturaTitulo =
                new Paragraph(
                        textoTitulo,
                        titulo
                );

        facturaTitulo.setAlignment(
                Element.ALIGN_RIGHT
        );

        derecha.addElement(
                facturaTitulo
        );

        Paragraph numero =
                new Paragraph(
                        construirNumeroFactura(
                                factura
                        ),
                        normal
                );

        numero.setAlignment(
                Element.ALIGN_RIGHT
        );

        derecha.addElement(
                numero
        );

        Paragraph fecha =
                new Paragraph(
                        "Fecha: "
                                + FORMATO_FECHA.format(
                                factura.fechaExpedicion()
                        ),
                        normal
                );

        fecha.setAlignment(
                Element.ALIGN_RIGHT
        );

        derecha.addElement(
                fecha
        );

        tabla.addCell(
                derecha
        );

        documento.add(
                tabla
        );
    }

    private void agregarDatosRectificacion(
            Document documento,
            FacturaResponse factura)
            throws Exception {

        if (!esRectificativa(
                factura
        )) {
            return;
        }

        Font titulo =
                new Font(
                        Font.HELVETICA,
                        10,
                        Font.BOLD
                );

        Font normal =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.NORMAL
                );

        PdfPTable tabla =
                new PdfPTable(
                        new float[]{
                                30,
                                70
                        }
                );

        tabla.setWidthPercentage(
                100
        );

        tabla.setSpacingAfter(
                mm(6)
        );

        agregarCelda(
                tabla,
                "RECTIFICACION",
                titulo,
                Element.ALIGN_LEFT
        );

        agregarCelda(
                tabla,
                "",
                titulo,
                Element.ALIGN_LEFT
        );

        agregarCelda(
                tabla,
                "Tipo fiscal",
                titulo,
                Element.ALIGN_LEFT
        );

        agregarCelda(
                tabla,
                factura.tipoFactura().name(),
                normal,
                Element.ALIGN_LEFT
        );

        agregarCelda(
                tabla,
                "Modalidad",
                titulo,
                Element.ALIGN_LEFT
        );

        agregarCelda(
                tabla,
                descripcionTipoRectificativa(
                        factura.tipoRectificativa()
                ),
                normal,
                Element.ALIGN_LEFT
        );

        agregarCelda(
                tabla,
                "Motivo",
                titulo,
                Element.ALIGN_LEFT
        );

        agregarCelda(
                tabla,
                valor(
                        factura.motivoRectificacion()
                ),
                normal,
                Element.ALIGN_LEFT
        );

        if (factura.tipoRectificativa()
                == TipoRectificativa.S) {

            agregarCelda(
                    tabla,
                    "Base rectificada",
                    titulo,
                    Element.ALIGN_LEFT
            );

            agregarCelda(
                    tabla,
                    importe(
                            factura.baseRectificada()
                    ),
                    normal,
                    Element.ALIGN_LEFT
            );

            agregarCelda(
                    tabla,
                    "Cuota rectificada",
                    titulo,
                    Element.ALIGN_LEFT
            );

            agregarCelda(
                    tabla,
                    importe(
                            factura.cuotaRectificada()
                    ),
                    normal,
                    Element.ALIGN_LEFT
            );

            if (factura.cuotaRecargoRectificada() != null) {

                agregarCelda(
                        tabla,
                        "Cuota recargo rectificada",
                        titulo,
                        Element.ALIGN_LEFT
                );

                agregarCelda(
                        tabla,
                        importe(
                                factura.cuotaRecargoRectificada()
                        ),
                        normal,
                        Element.ALIGN_LEFT
                );
            }
        }

        documento.add(
                tabla
        );

        agregarFacturasRectificadas(
                documento,
                factura,
                titulo,
                normal
        );
    }

    private void agregarFacturasRectificadas(
            Document documento,
            FacturaResponse factura,
            Font titulo,
            Font normal)
            throws Exception {

        if (factura.facturasRectificadas() == null
                || factura.facturasRectificadas().isEmpty()) {

            return;
        }

        Paragraph encabezado =
                new Paragraph(
                        "Facturas rectificadas:",
                        titulo
                );

        encabezado.setSpacingAfter(
                mm(1)
        );

        documento.add(
                encabezado
        );

        for (FacturaRectificadaResponse original
                : factura.facturasRectificadas()) {

            if (original == null) {
                continue;
            }

            String numeroFactura =
                    valor(
                            original.serieCodigo()
                    )
                            + "-"
                            + original.numero();

            String fecha =
                    original.fechaExpedicion() == null
                            ? ""
                            : FORMATO_FECHA.format(
                            original.fechaExpedicion()
                    );

            StringBuilder texto =
                    new StringBuilder();

            texto.append(
                    numeroFactura
            );

            if (!fecha.isBlank()) {

                texto.append(
                        " | Fecha: "
                );

                texto.append(
                        fecha
                );
            }

            if (original.total() != null) {

                texto.append(
                        " | Total original: "
                );

                texto.append(
                        importe(
                                original.total()
                        )
                );
            }

            Paragraph linea =
                    new Paragraph(
                            texto.toString(),
                            normal
                    );

            linea.setSpacingAfter(
                    mm(1)
            );

            documento.add(
                    linea
            );
        }

        documento.add(
                new Paragraph(
                        " ",
                        normal
                )
        );
    }

    private String descripcionTipoRectificativa(
            TipoRectificativa tipo) {

        if (tipo == null) {
            return "";
        }

        return switch (tipo) {
            case I -> "I - Por diferencias";
            case S -> "S - Por sustitucion";
        };
    }

    private boolean esRectificativa(
            FacturaResponse factura) {

        return factura != null
                && factura.tipoFactura() != null
                && factura.tipoFactura()
                .esRectificativa();
    }

    private boolean esSimplificada(
            FacturaResponse factura) {

        return factura != null
                && factura.tipoFactura()
                == TipoFactura.F2;
    }

    private boolean esSinDestinatario(
            FacturaResponse factura) {

        return factura != null
                && (
                factura.tipoFactura() == TipoFactura.F2
                        || factura.tipoFactura() == TipoFactura.R5
        );
    }

    private void agregarDatosFiscales(
            Document documento,
            Factura facturaPersistida,
            FacturaResponse factura)
            throws Exception {

        boolean sinDestinatario =
                esSinDestinatario(
                        factura
                );

        PdfPTable tabla =
                new PdfPTable(
                        sinDestinatario
                                ? new float[]{
                                100
                        }
                                : new float[]{
                                50,
                                50
                        }
                );

        tabla.setWidthPercentage(
                100
        );

        tabla.setSpacingAfter(
                mm(6)
        );

        Font titulo =
                new Font(
                        Font.HELVETICA,
                        10,
                        Font.BOLD
                );

        Font normal =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.NORMAL
                );

        PdfPCell emisor =
                new PdfPCell();

        emisor.setPadding(
                mm(3)
        );

        emisor.addElement(
                new Paragraph(
                        "EMISOR",
                        titulo
                )
        );

        emisor.addElement(
                new Paragraph(
                        valor(
                                facturaPersistida.getEmpresaRazonSocial()
                        ),
                        normal
                )
        );

        emisor.addElement(
                new Paragraph(
                        "NIF: "
                                + valor(
                                facturaPersistida.getEmpresaNif()
                        ),
                        normal
                )
        );

        agregarDireccionEmpresa(
                emisor,
                facturaPersistida,
                normal
        );

        tabla.addCell(
                emisor
        );

        if (!sinDestinatario) {

            PdfPCell cliente =
                    new PdfPCell();

            cliente.setPadding(
                    mm(3)
            );

            cliente.addElement(
                    new Paragraph(
                            "DESTINATARIO",
                            titulo
                    )
            );

            cliente.addElement(
                    new Paragraph(
                            valor(
                                    factura.clienteNombre()
                            ),
                            normal
                    )
            );

            if (factura.clienteNif() != null
                    && !factura.clienteNif().isBlank()) {

                cliente.addElement(
                        new Paragraph(
                                "NIF: "
                                        + factura.clienteNif(),
                                normal
                        )
                );
            }

            agregarDireccionCliente(
                    cliente,
                    factura,
                    normal
            );

            tabla.addCell(
                    cliente
            );
        }

        documento.add(
                tabla
        );
    }

    private void agregarLineas(
            Document documento,
            FacturaResponse factura)
            throws Exception {

        Font cabecera =
                new Font(
                        Font.HELVETICA,
                        8,
                        Font.BOLD
                );

        Font normal =
                new Font(
                        Font.HELVETICA,
                        8,
                        Font.NORMAL
                );

        PdfPTable tabla =
                new PdfPTable(
                        new float[]{
                                38,
                                10,
                                14,
                                12,
                                13,
                                13
                        }
                );

        tabla.setWidthPercentage(
                100
        );

        tabla.setHeaderRows(
                1
        );

        agregarCabeceraCelda(
                tabla,
                "Descripcion",
                cabecera
        );

        agregarCabeceraCelda(
                tabla,
                "Cantidad",
                cabecera
        );

        agregarCabeceraCelda(
                tabla,
                "Precio",
                cabecera
        );

        agregarCabeceraCelda(
                tabla,
                "Impuesto",
                cabecera
        );

        agregarCabeceraCelda(
                tabla,
                "Base",
                cabecera
        );

        agregarCabeceraCelda(
                tabla,
                "Total",
                cabecera
        );

        for (FacturaLineaResponse linea
                : factura.lineas()) {

            agregarCelda(
                    tabla,
                    valor(
                            linea.descripcion()
                    ),
                    normal,
                    Element.ALIGN_LEFT
            );

            agregarCelda(
                    tabla,
                    numero(
                            linea.cantidad()
                    ),
                    normal,
                    Element.ALIGN_RIGHT
            );

            agregarCelda(
                    tabla,
                    importe(
                            linea.precioUnitario()
                    ),
                    normal,
                    Element.ALIGN_RIGHT
            );

            String impuesto =
                    descripcionImpuestoLinea(
                            linea
                    );

            agregarCelda(
                    tabla,
                    impuesto,
                    normal,
                    Element.ALIGN_CENTER
            );

            agregarCelda(
                    tabla,
                    importe(
                            linea.baseImponible()
                    ),
                    normal,
                    Element.ALIGN_RIGHT
            );

            agregarCelda(
                    tabla,
                    importe(
                            linea.total()
                    ),
                    normal,
                    Element.ALIGN_RIGHT
            );
        }

        tabla.setSpacingAfter(
                mm(5)
        );

        documento.add(
                tabla
        );
    }

    private String descripcionImpuestoLinea(
            FacturaLineaResponse linea) {

        StringBuilder descripcion =
                new StringBuilder();

        if (linea.tipoImpuesto() == null) {

            descripcion.append("-");

        } else {

            descripcion.append(
                    linea.tipoImpuesto().name()
            );
        }

        if (linea.porcentajeImpuesto() != null) {

            descripcion
                    .append(" ")
                    .append(
                            numero(
                                    linea.porcentajeImpuesto()
                            )
                    )
                    .append("%");
        }

        if (linea.porcentajeRecargoEquivalencia() != null) {
            descripcion
                    .append(" + RE ")
                    .append(
                            numero(
                                    linea.porcentajeRecargoEquivalencia()
                            )
                    )
                    .append("%");
        }

        TratamientoFiscal tratamiento =
                linea.tratamientoFiscal() == null
                        ? TratamientoFiscal.S1
                        : linea.tratamientoFiscal();

        if (tratamiento == TratamientoFiscal.S1) {
            return descripcion.toString();
        }

        if (tratamiento.esExenta()) {

            return descripcion
                    + " - Exenta "
                    + tratamiento.name();
        }

        if (tratamiento.esNoSujeta()) {

            return descripcion
                    + " - No sujeta "
                    + tratamiento.name();
        }

        if (tratamiento.esInversionSujetoPasivo()) {

            return descripcion
                    + " - Inversion sujeto pasivo "
                    + tratamiento.name();
        }

        return descripcion
                + " - "
                + tratamiento.name();
    }

    private void agregarTotales(
            Document documento,
            FacturaResponse factura)
            throws Exception {

        PdfPTable tabla =
                new PdfPTable(
                        new float[]{
                                70,
                                30
                        }
                );

        tabla.setWidthPercentage(
                100
        );

        Font normal =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.NORMAL
                );

        Font total =
                new Font(
                        Font.HELVETICA,
                        11,
                        Font.BOLD
                );

        agregarTotal(
                tabla,
                "Base imponible",
                importe(
                        factura.baseImponible()
                ),
                normal
        );

        agregarTotal(
                tabla,
                "Cuota impuesto",
                importe(
                        factura.cuotaImpuesto()
                ),
                normal
        );

        BigDecimal recargoEquivalencia =
                calcularRecargoEquivalenciaTotal(
                        factura
                );

        if (recargoEquivalencia.signum() != 0) {
            agregarTotal(
                    tabla,
                    "Recargo equivalencia",
                    importe(recargoEquivalencia),
                    normal
            );
        }

        agregarTotal(
                tabla,
                "TOTAL",
                importe(
                        factura.total()
                ),
                total
        );

        tabla.setSpacingAfter(
                mm(5)
        );

        documento.add(
                tabla
        );
    }

    private BigDecimal calcularRecargoEquivalenciaTotal(
            FacturaResponse factura) {

        if (factura.lineas() == null) {
            return BigDecimal.ZERO.setScale(2);
        }

        BigDecimal total = BigDecimal.ZERO;

        for (FacturaLineaResponse linea : factura.lineas()) {
            if (linea.cuotaRecargoEquivalencia() != null) {
                total = total.add(
                        linea.cuotaRecargoEquivalencia()
                );
            }
        }

        return total.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    private void agregarObservaciones(
            Document documento,
            FacturaResponse factura)
            throws Exception {

        if (factura.observaciones() == null
                || factura.observaciones()
                .isBlank()) {

            return;
        }

        Font titulo =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.BOLD
                );

        Font normal =
                new Font(
                        Font.HELVETICA,
                        9,
                        Font.NORMAL
                );

        documento.add(
                new Paragraph(
                        "Observaciones:",
                        titulo
                )
        );

        documento.add(
                new Paragraph(
                        factura.observaciones(),
                        normal
                )
        );
    }

    private void agregarDireccionEmpresa(
            PdfPCell celda,
            Factura facturaPersistida,
            Font fuente) {

        String direccion =
                unirNoVacios(
                        facturaPersistida.getEmpresaDireccion(),
                        facturaPersistida.getEmpresaCodigoPostal(),
                        facturaPersistida.getEmpresaMunicipio(),
                        facturaPersistida.getEmpresaProvincia()
                );

        if (!direccion.isBlank()) {

            celda.addElement(
                    new Paragraph(
                            direccion,
                            fuente
                    )
            );
        }
    }

    private void agregarDireccionCliente(
            PdfPCell celda,
            FacturaResponse factura,
            Font fuente) {

        String direccion =
                unirNoVacios(
                        factura.clienteDireccion(),
                        factura.clienteCodigoPostal(),
                        factura.clienteMunicipio(),
                        factura.clienteProvincia()
                );

        if (!direccion.isBlank()) {

            celda.addElement(
                    new Paragraph(
                            direccion,
                            fuente
                    )
            );
        }
    }

    private void agregarCabeceraCelda(
            PdfPTable tabla,
            String texto,
            Font fuente) {

        PdfPCell celda =
                new PdfPCell(
                        new Phrase(
                                texto,
                                fuente
                        )
                );

        celda.setPadding(
                mm(2)
        );

        celda.setHorizontalAlignment(
                Element.ALIGN_CENTER
        );

        tabla.addCell(
                celda
        );
    }

    private void agregarCelda(
            PdfPTable tabla,
            String texto,
            Font fuente,
            int alineacion) {

        PdfPCell celda =
                new PdfPCell(
                        new Phrase(
                                texto,
                                fuente
                        )
                );

        celda.setPadding(
                mm(1.5f)
        );

        celda.setHorizontalAlignment(
                alineacion
        );

        tabla.addCell(
                celda
        );
    }

    private void agregarTotal(
            PdfPTable tabla,
            String concepto,
            String valor,
            Font fuente) {

        PdfPCell izquierda =
                new PdfPCell(
                        new Phrase(
                                concepto,
                                fuente
                        )
                );

        izquierda.setPadding(
                mm(2)
        );

        izquierda.setHorizontalAlignment(
                Element.ALIGN_RIGHT
        );

        tabla.addCell(
                izquierda
        );

        PdfPCell derecha =
                new PdfPCell(
                        new Phrase(
                                valor,
                                fuente
                        )
                );

        derecha.setPadding(
                mm(2)
        );

        derecha.setHorizontalAlignment(
                Element.ALIGN_RIGHT
        );

        tabla.addCell(
                derecha
        );
    }

    private String construirNumeroFactura(
            FacturaResponse factura) {

        return valor(
                factura.serieCodigo()
        )
                + "-"
                + factura.numero();
    }

    private String importe(
            BigDecimal valor) {

        if (valor == null) {
            return "0.00 EUR";
        }

        return valor
                .setScale(
                        2,
                        RoundingMode.HALF_UP
                )
                .toPlainString()
                + " EUR";
    }

    private String numero(
            BigDecimal valor) {

        if (valor == null) {
            return "0";
        }

        return valor
                .stripTrailingZeros()
                .toPlainString();
    }

    private String unirNoVacios(
            String... valores) {

        StringBuilder resultado =
                new StringBuilder();

        for (String valor : valores) {

            if (valor == null
                    || valor.isBlank()) {

                continue;
            }

            if (!resultado.isEmpty()) {
                resultado.append(" ");
            }

            resultado.append(
                    valor.trim()
            );
        }

        return resultado.toString();
    }

    private String valor(
            String valor) {

        return valor == null
                ? ""
                : valor.trim();
    }

    private String valorOpcional(
            String valor) {

        return valor == null
                ? ""
                : valor.trim();
    }

    private float mm(
            float milimetros) {

        return milimetros
                * 72.0f
                / 25.4f;
    }
}