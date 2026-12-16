package com.mercagestion.service.impl;

import com.mercagestion.exception.SolicitudInvalidaException;
import com.mercagestion.service.LectorArchivo;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvException;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class LectorArchivoImpl implements LectorArchivo {

    @Override
    public List<List<String>> leerFilas(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new SolicitudInvalidaException("Adjunte un archivo CSV o Excel con las deudas.");
        }
        String nombre = archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename().toLowerCase(Locale.ROOT);
        try {
            if (nombre.endsWith(".csv")) {
                return leerCsv(archivo.getBytes());
            }
            if (nombre.endsWith(".xlsx") || nombre.endsWith(".xls")) {
                return leerExcel(archivo);
            }
        } catch (IOException | CsvException e) {
            throw new SolicitudInvalidaException("No se pudo leer el archivo. Verifique que no esté dañado.");
        }
        throw new SolicitudInvalidaException("El archivo debe ser CSV o Excel (.xlsx).");
    }

    private List<List<String>> leerCsv(byte[] bytes) throws IOException, CsvException {
        String texto = decodificar(bytes);
        if (texto.startsWith("\uFEFF")) {
            texto = texto.substring(1);
        }
        char separador = detectarSeparador(texto);
        List<List<String>> filas = new ArrayList<>();
        try (CSVReader lector = new CSVReaderBuilder(new StringReader(texto))
                .withCSVParser(new CSVParserBuilder().withSeparator(separador).build())
                .build()) {
            for (String[] fila : lector.readAll()) {
                filas.add(Arrays.asList(fila));
            }
        }
        return filas;
    }

    private char detectarSeparador(String texto) {
        int fin = texto.indexOf('\n');
        String primera = fin < 0 ? texto : texto.substring(0, fin);
        long puntoYComa = primera.chars().filter(c -> c == ';').count();
        long coma = primera.chars().filter(c -> c == ',').count();
        return puntoYComa > coma ? ';' : ',';
    }

    private String decodificar(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            return new String(bytes, Charset.forName("windows-1252"));
        }
    }

    private List<List<String>> leerExcel(MultipartFile archivo) throws IOException {
        List<List<String>> filas = new ArrayList<>();
        try (InputStream entrada = archivo.getInputStream(); Workbook libro = WorkbookFactory.create(entrada)) {
            Sheet hoja = libro.getSheetAt(0);
            FormulaEvaluator evaluador = libro.getCreationHelper().createFormulaEvaluator();
            DataFormatter formato = new DataFormatter();
            for (int r = 0; r <= hoja.getLastRowNum(); r++) {
                Row fila = hoja.getRow(r);
                List<String> celdas = new ArrayList<>();
                if (fila != null) {
                    int ultima = fila.getLastCellNum();
                    for (int c = 0; c < ultima; c++) {
                        Cell celda = fila.getCell(c);
                        celdas.add(celda == null ? "" : formato.formatCellValue(celda, evaluador));
                    }
                }
                filas.add(celdas);
            }
        }
        return filas;
    }
}
