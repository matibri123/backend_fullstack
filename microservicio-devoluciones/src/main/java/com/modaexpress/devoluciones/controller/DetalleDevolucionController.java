package com.modaexpress.devoluciones.controller;

import com.modaexpress.devoluciones.dto.*;
import com.modaexpress.devoluciones.service.DetalleDevolucionService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/devoluciones/{devolucionId}/detalles")
@PreAuthorize("hasRole('ADMIN')")
public class DetalleDevolucionController {

    private final DetalleDevolucionService detalleService;

    public DetalleDevolucionController(
            DetalleDevolucionService detalleService) {

        this.detalleService = detalleService;
    }

    @PatchMapping("/{detalleId}/recepcion")
    public ResponseEntity<DetalleDevolucionResponse> recibir(
            @PathVariable Long devolucionId,
            @PathVariable Long detalleId,
            Authentication authentication) {

        return ResponseEntity.ok(
            detalleService.recibir(
                devolucionId,
                detalleId,
                authentication
            )
        );
    }

    @PatchMapping("/{detalleId}/inspeccion")
    public ResponseEntity<DetalleDevolucionResponse> inspeccionar(
            @PathVariable Long devolucionId,
            @PathVariable Long detalleId,
            @Valid @RequestBody InspeccionarProductoRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
            detalleService.inspeccionar(
                devolucionId,
                detalleId,
                request,
                authentication
            )
        );
    }
}
