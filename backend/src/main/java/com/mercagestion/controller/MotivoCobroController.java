package com.mercagestion.controller;

import com.mercagestion.dto.MotivoCobroRequest;
import com.mercagestion.dto.MotivoCobroResponse;
import com.mercagestion.security.Roles;
import com.mercagestion.service.MotivoCobroService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/motivos-cobro")
@RequiredArgsConstructor
public class MotivoCobroController {

    private final MotivoCobroService motivoCobroService;

    @GetMapping
    @PreAuthorize(Roles.ADMIN_O_CAJERO)
    public ResponseEntity<List<MotivoCobroResponse>> listar(
            @RequestParam(name = "soloActivos", defaultValue = "false") boolean soloActivos) {
        return ResponseEntity.ok(motivoCobroService.listar(soloActivos));
    }

    @PostMapping
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<MotivoCobroResponse> crear(@Valid @RequestBody MotivoCobroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(motivoCobroService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<MotivoCobroResponse> editar(@PathVariable("id") Long id,
                                                      @Valid @RequestBody MotivoCobroRequest request) {
        return ResponseEntity.ok(motivoCobroService.editar(id, request));
    }
}
