package com.mercagestion.controller;

import com.mercagestion.dto.PageResponse;
import com.mercagestion.dto.SocioRequest;
import com.mercagestion.dto.SocioResponse;
import com.mercagestion.enums.Estado;
import com.mercagestion.security.Roles;
import com.mercagestion.service.SocioService;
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
@RequestMapping("/api/socios")
@RequiredArgsConstructor
public class SocioController {

    private final SocioService socioService;

    @GetMapping
    @PreAuthorize(Roles.ADMIN_O_CAJERO)
    public ResponseEntity<PageResponse<SocioResponse>> buscar(
            @RequestParam(name = "q", defaultValue = "") String q,
            @RequestParam(name = "estado", required = false) Estado estado,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return ResponseEntity.ok(socioService.buscar(q, estado, page, size));
    }

    @PostMapping
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<SocioResponse> crear(@Valid @RequestBody SocioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(socioService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<SocioResponse> editar(@PathVariable("id") Long id, @Valid @RequestBody SocioRequest request) {
        return ResponseEntity.ok(socioService.editar(id, request));
    }
}
