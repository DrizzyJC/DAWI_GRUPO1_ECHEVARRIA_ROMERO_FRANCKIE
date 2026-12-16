package com.mercagestion.controller;

import com.mercagestion.dto.DeudaRequest;
import com.mercagestion.dto.DeudaResponse;
import com.mercagestion.dto.EstadoCuentaResponse;
import com.mercagestion.dto.ItemDeudaResponse;
import com.mercagestion.dto.LoteResponse;
import com.mercagestion.dto.MasivaRequest;
import com.mercagestion.security.Roles;
import com.mercagestion.service.CargaMasivaService;
import com.mercagestion.service.DeudaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DeudaController {

    private final DeudaService deudaService;
    private final CargaMasivaService cargaMasivaService;

    @PostMapping("/deudas")
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<DeudaResponse> crear(@Valid @RequestBody DeudaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deudaService.crear(request));
    }

    @PostMapping("/deudas/masivas")
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<LoteResponse> generarMasiva(@Valid @RequestBody MasivaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cargaMasivaService.generarMasiva(request));
    }

    @PostMapping(value = "/deudas/carga", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<LoteResponse> cargarArchivo(@RequestPart("archivo") MultipartFile archivo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cargaMasivaService.cargarArchivo(archivo));
    }

    @PatchMapping("/items-deuda/{id}/anular")
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<ItemDeudaResponse> anularItem(@PathVariable("id") Long id) {
        return ResponseEntity.ok(deudaService.anularItem(id));
    }

    @GetMapping("/socios/{id}/deudas")
    @PreAuthorize(Roles.ADMIN_O_CAJERO)
    public ResponseEntity<EstadoCuentaResponse> estadoCuentaSocio(@PathVariable("id") Long id) {
        return ResponseEntity.ok(deudaService.estadoCuentaSocio(id));
    }

    @GetMapping("/asociacion/deudas")
    @PreAuthorize(Roles.ADMIN_O_CAJERO)
    public ResponseEntity<EstadoCuentaResponse> estadoCuentaAsociacion() {
        return ResponseEntity.ok(deudaService.estadoCuentaAsociacion());
    }
}
