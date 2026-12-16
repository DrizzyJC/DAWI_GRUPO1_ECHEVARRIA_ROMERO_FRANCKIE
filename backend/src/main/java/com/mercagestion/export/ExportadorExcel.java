package com.mercagestion.export;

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
import java.io.IOException;
import java.io.UncheckedIOException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class ExportadorExcel implements ExportadorReporte {

    private static final int ANCHO_COLUMNA = 20 * 256;

    @Override
    public FormatoExportacion formato() {
        return FormatoExportacion.EXCEL;
    }

    @Override
    public String contentType() {
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    @Override
    public String extension() {
        return ".xlsx";
    }

    @Override
    public byte[] exportarCajaDiario(ReporteCajaResponse reporte) {
        try (Workbook libro = new XSSFWorkbook()) {
            Sheet hoja = libro.createSheet("Caja del día");
            CellStyle negrita = estiloNegrita(libro);
            CellStyle dinero = estiloDinero(libro);
            int fila = 0;
            texto(hoja.createRow(fila++), 0, "Caja del día " + reporte.fecha(), negrita);
            fila++;
            Row cabecera = hoja.createRow(fila++);
            String[] titulos = {"Hora", "Titular", "Medio de pago", "Ítems", "Cajero", "Total (S/)"};
            for (int i = 0; i < titulos.length; i++) {
                texto(cabecera, i, titulos[i], negrita);
            }
            for (CajaPagoResponse pago : reporte.pagos()) {
                Row datos = hoja.createRow(fila++);
                texto(datos, 0, pago.hora(), null);
                texto(datos, 1, pago.titular(), null);
                texto(datos, 2, pago.medioPago().name(), null);
                numero(datos, 3, pago.cantidadItems(), null);
                texto(datos, 4, pago.usuario(), null);
                numero(datos, 5, pago.total().doubleValue(), dinero);
            }
            Row total = hoja.createRow(fila++);
            texto(total, 0, "Total del día", negrita);
            numero(total, 5, reporte.totalGeneral().doubleValue(), dinero);
            fila++;
            texto(hoja.createRow(fila++), 0, "Por medio de pago", negrita);
            for (TotalPorMedioResponse medio : reporte.porMedioPago()) {
                Row datos = hoja.createRow(fila++);
                texto(datos, 0, medio.medioPago().name(), null);
                numero(datos, 3, medio.cantidad(), null);
                numero(datos, 5, medio.total().doubleValue(), dinero);
            }
            fila++;
            texto(hoja.createRow(fila++), 0, "Por cajero", negrita);
            for (TotalPorUsuarioResponse usuario : reporte.porUsuario()) {
                Row datos = hoja.createRow(fila++);
                texto(datos, 0, usuario.usuario(), null);
                numero(datos, 3, usuario.cantidad(), null);
                numero(datos, 5, usuario.total().doubleValue(), dinero);
            }
            anchos(hoja, 6);
            return convertir(libro);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el archivo Excel.", e);
        }
    }

    @Override
    public byte[] exportarDeudasPorSocio(ReporteDeudasResponse reporte) {
        try (Workbook libro = new XSSFWorkbook()) {
            Sheet hoja = libro.createSheet("Deudas por socio");
            CellStyle negrita = estiloNegrita(libro);
            CellStyle dinero = estiloDinero(libro);
            int fila = 0;
            texto(hoja.createRow(fila++), 0, "Deudas pendientes por socio", negrita);
            fila++;
            Row cabecera = hoja.createRow(fila++);
            String[] titulos = {"Socio", "DNI", "Puesto", "Motivo", "Descripción", "Fecha de emisión", "Importe (S/)"};
            for (int i = 0; i < titulos.length; i++) {
                texto(cabecera, i, titulos[i], negrita);
            }
            for (DeudaSocioResponse socio : reporte.socios()) {
                for (DeudaPuestoResponse puesto : socio.puestos()) {
                    for (DeudaItemReporteResponse item : puesto.items()) {
                        Row datos = hoja.createRow(fila++);
                        texto(datos, 0, socio.titular().nombre(), null);
                        texto(datos, 1, socio.titular().dni() == null ? "" : socio.titular().dni(), null);
                        texto(datos, 2, puesto.puestoCodigo(), null);
                        texto(datos, 3, item.motivo(), null);
                        texto(datos, 4, item.descripcion() == null ? "" : item.descripcion(), null);
                        texto(datos, 5, item.fechaEmision().toString(), null);
                        numero(datos, 6, item.importe().doubleValue(), dinero);
                    }
                }
            }
            fila++;
            Row total = hoja.createRow(fila);
            texto(total, 0, "Total pendiente", negrita);
            numero(total, 6, reporte.totalGeneral().doubleValue(), dinero);
            anchos(hoja, 7);
            return convertir(libro);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el archivo Excel.", e);
        }
    }

    private byte[] convertir(Workbook libro) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        libro.write(salida);
        return salida.toByteArray();
    }

    private void texto(Row fila, int columna, String valor, CellStyle estilo) {
        Cell celda = fila.createCell(columna);
        celda.setCellValue(valor);
        if (estilo != null) {
            celda.setCellStyle(estilo);
        }
    }

    private void numero(Row fila, int columna, double valor, CellStyle estilo) {
        Cell celda = fila.createCell(columna);
        celda.setCellValue(valor);
        if (estilo != null) {
            celda.setCellStyle(estilo);
        }
    }

    private CellStyle estiloNegrita(Workbook libro) {
        Font fuente = libro.createFont();
        fuente.setBold(true);
        CellStyle estilo = libro.createCellStyle();
        estilo.setFont(fuente);
        return estilo;
    }

    private CellStyle estiloDinero(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        estilo.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
        return estilo;
    }

    private void anchos(Sheet hoja, int columnas) {
        for (int i = 0; i < columnas; i++) {
            hoja.setColumnWidth(i, ANCHO_COLUMNA);
        }
    }
}
