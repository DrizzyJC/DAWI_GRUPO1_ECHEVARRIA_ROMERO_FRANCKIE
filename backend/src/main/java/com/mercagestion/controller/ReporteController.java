package com.mercagestion.controller;

import com.mercagestion.dto.ArchivoExportado;
import com.mercagestion.dto.ReporteCajaResponse;
import com.mercagestion.dto.ReporteDeudasResponse;
import com.mercagestion.enums.FormatoExportacion;
import com.mercagestion.enums.TipoReporte;
import com.mercagestion.security.Roles;
import com.mercagestion.service.ReporteService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
@PreAuthorize(Roles.ADMIN_O_CAJERO)
@RequiredArgsConstructor
public class ReporteController {

    private final ReporteService reporteService;

    @GetMapping("/caja-diario")
    public ResponseEntity<ReporteCajaResponse> cajaDiario(
            @RequestParam(name = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(reporteService.cajaDiario(fecha));
    }

    @GetMapping("/deudas-por-socio")
    public ResponseEntity<ReporteDeudasResponse> deudasPorSocio(
            @RequestParam(name = "socioId", required = false) Long socioId) {
        return ResponseEntity.ok(reporteService.deudasPorSocio(socioId));
    }

    @GetMapping("/{tipo}/exportar")
    public ResponseEntity<byte[]> exportar(
            @PathVariable("tipo") String tipo,
            @RequestParam(name = "formato") String formato,
            @RequestParam(name = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(name = "socioId", required = false) Long socioId) {
        ArchivoExportado archivo = reporteService.exportar(TipoReporte.desdeRuta(tipo),
                FormatoExportacion.desdeTexto(formato), fecha, socioId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + archivo.nombre() + "\"")
                .contentType(MediaType.parseMediaType(archivo.contentType()))
                .body(archivo.contenido());
    }
}
