package com.mercagestion.controller;

import com.mercagestion.dto.PageResponse;
import com.mercagestion.dto.PuestoRequest;
import com.mercagestion.dto.PuestoResponse;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.TipoPropietario;
import com.mercagestion.security.Roles;
import com.mercagestion.service.PuestoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/puestos")
@RequiredArgsConstructor
public class PuestoController {

    private final PuestoService puestoService;

    @GetMapping
    @PreAuthorize(Roles.ADMIN_O_CAJERO)
    public ResponseEntity<PageResponse<PuestoResponse>> buscar(
            @RequestParam(name = "q", defaultValue = "") String q,
            @RequestParam(name = "socioId", required = false) Long socioId,
            @RequestParam(name = "tipo", required = false) TipoPropietario tipo,
            @RequestParam(name = "estado", required = false) Estado estado,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return ResponseEntity.ok(puestoService.buscar(q, socioId, tipo, estado, page, size));
    }

    @PostMapping
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<PuestoResponse> crear(@Valid @RequestBody PuestoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(puestoService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<PuestoResponse> editar(@PathVariable("id") Long id, @Valid @RequestBody PuestoRequest request) {
        return ResponseEntity.ok(puestoService.editar(id, request));
    }
}
