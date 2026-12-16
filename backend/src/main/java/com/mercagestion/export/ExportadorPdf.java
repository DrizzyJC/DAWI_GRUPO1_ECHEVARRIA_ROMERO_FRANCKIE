package com.mercagestion.export;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mercagestion.dto.CajaPagoResponse;
import com.mercagestion.dto.DeudaItemReporteResponse;
import com.mercagestion.dto.DeudaPuestoResponse;
import com.mercagestion.dto.DeudaSocioResponse;
import com.mercagestion.dto.ReporteCajaResponse;
import com.mercagestion.dto.ReporteDeudasResponse;
import com.mercagestion.dto.TotalPorMedioResponse;
import com.mercagestion.dto.TotalPorUsuarioResponse;
import com.mercagestion.enums.FormatoExportacion;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ExportadorPdf implements ExportadorReporte {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FunctionalInterface
    private interface Contenido {
        void escribir(Document documento) throws DocumentException;
    }

    @Override
    public FormatoExportacion formato() {
        return FormatoExportacion.PDF;
    }

    @Override
    public String contentType() {
        return "application/pdf";
    }

    @Override
    public String extension() {
        return ".pdf";
    }

    @Override
    public byte[] exportarCajaDiario(ReporteCajaResponse reporte) {
        return generar(documento -> {
            documento.add(new Paragraph("MercaGestión: caja del día", fuente(FontFactory.HELVETICA_BOLD, 16)));
            documento.add(new Paragraph("Fecha: " + reporte.fecha().format(FECHA), fuente(FontFactory.HELVETICA, 10)));

            PdfPTable pagos = tabla(1.2f, 3.2f, 2.2f, 1f, 2.6f, 1.6f);
            cabecera(pagos, "Hora", "Titular", "Medio de pago", "Ítems", "Cajero", "Total");
            for (CajaPagoResponse pago : reporte.pagos()) {
                celda(pagos, pago.hora(), false);
                celda(pagos, pago.titular(), false);
                celda(pagos, pago.medioPago().name(), false);
                celda(pagos, String.valueOf(pago.cantidadItems()), true);
                celda(pagos, pago.usuario(), false);
                celda(pagos, soles(pago.total()), true);
            }
            if (reporte.pagos().isEmpty()) {
                documento.add(new Paragraph("No se registraron pagos en esta fecha.", fuente(FontFactory.HELVETICA, 10)));
            } else {
                documento.add(pagos);
            }

            documento.add(new Paragraph(" "));
            PdfPTable medios = tabla(4f, 1.5f, 2f);
            cabecera(medios, "Por medio de pago", "Pagos", "Total");
            for (TotalPorMedioResponse medio : reporte.porMedioPago()) {
                celda(medios, medio.medioPago().name(), false);
                celda(medios, String.valueOf(medio.cantidad()), true);
                celda(medios, soles(medio.total()), true);
            }
            documento.add(medios);

            PdfPTable usuarios = tabla(4f, 1.5f, 2f);
            cabecera(usuarios, "Por cajero", "Pagos", "Total");
            for (TotalPorUsuarioResponse usuario : reporte.porUsuario()) {
                celda(usuarios, usuario.usuario(), false);
                celda(usuarios, String.valueOf(usuario.cantidad()), true);
                celda(usuarios, soles(usuario.total()), true);
            }
            documento.add(usuarios);

            documento.add(new Paragraph(" "));
            documento.add(new Paragraph("Total del día: " + soles(reporte.totalGeneral()), fuente(FontFactory.HELVETICA_BOLD, 12)));
        });
    }

    @Override
    public byte[] exportarDeudasPorSocio(ReporteDeudasResponse reporte) {
        return generar(documento -> {
            documento.add(new Paragraph("MercaGestión: deudas pendientes por socio", fuente(FontFactory.HELVETICA_BOLD, 16)));
            documento.add(new Paragraph("Generado el " + reporte.generadoEn().format(FECHA_HORA)
                    + ". Solo incluye ítems pendientes de pago.", fuente(FontFactory.HELVETICA, 10)));

            for (DeudaSocioResponse socio : reporte.socios()) {
                String nombre = socio.titular().nombre()
                        + (socio.titular().dni() == null ? "" : " (DNI " + socio.titular().dni() + ")");
                documento.add(new Paragraph(" "));
                documento.add(new Paragraph(nombre + ": " + soles(socio.subtotal()), fuente(FontFactory.HELVETICA_BOLD, 11)));
                PdfPTable tabla = tabla(1.3f, 3f, 1.6f, 1.8f);
                cabecera(tabla, "Puesto", "Motivo", "Emitido", "Importe");
                for (DeudaPuestoResponse puesto : socio.puestos()) {
                    for (DeudaItemReporteResponse item : puesto.items()) {
                        celda(tabla, puesto.puestoCodigo(), false);
                        celda(tabla, item.descripcion() == null ? item.motivo() : item.motivo() + " (" + item.descripcion() + ")", false);
                        celda(tabla, item.fechaEmision().format(FECHA), false);
                        celda(tabla, soles(item.importe()), true);
                    }
                    celda(tabla, "Subtotal " + puesto.puestoCodigo(), false);
                    celda(tabla, "", false);
                    celda(tabla, "", false);
                    celda(tabla, soles(puesto.subtotal()), true);
                }
                documento.add(tabla);
            }
            if (reporte.socios().isEmpty()) {
                documento.add(new Paragraph("No hay deudas pendientes.", fuente(FontFactory.HELVETICA, 10)));
            }
            documento.add(new Paragraph(" "));
            documento.add(new Paragraph("Total pendiente (" + reporte.cantidadItems() + " ítems): "
                    + soles(reporte.totalGeneral()), fuente(FontFactory.HELVETICA_BOLD, 12)));
        });
    }

    private byte[] generar(Contenido contenido) {
        Document documento = new Document(PageSize.A4, 36, 36, 36, 36);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(documento, salida);
            documento.open();
            contenido.escribir(documento);
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo generar el PDF.", e);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return salida.toByteArray();
    }

    private Font fuente(String nombre, float tamano) {
        return FontFactory.getFont(nombre, tamano);
    }

    private PdfPTable tabla(float... anchos) {
        PdfPTable tabla = new PdfPTable(anchos);
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(6);
        return tabla;
    }

    private void cabecera(PdfPTable tabla, String... titulos) {
        for (String titulo : titulos) {
            PdfPCell celda = new PdfPCell(new Phrase(titulo, fuente(FontFactory.HELVETICA_BOLD, 9)));
            celda.setPadding(4);
            tabla.addCell(celda);
        }
    }

    private void celda(PdfPTable tabla, String texto, boolean derecha) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente(FontFactory.HELVETICA, 9)));
        celda.setPadding(3);
        if (derecha) {
            celda.setHorizontalAlignment(Element.ALIGN_RIGHT);
        }
        tabla.addCell(celda);
    }

    private String soles(BigDecimal importe) {
        return String.format(Locale.US, "S/ %,.2f", importe);
    }
}
