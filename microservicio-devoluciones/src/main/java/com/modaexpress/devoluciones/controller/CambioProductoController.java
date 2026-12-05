package com.modaexpress.devoluciones.controller;

import com.modaexpress.devoluciones.dto.DevolucionResponse;
import com.modaexpress.devoluciones.service.CambioProductoService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/devoluciones/{devolucionId}/cambio")
@PreAuthorize("hasRole('ADMIN')")
public class CambioProductoController {

    private final CambioProductoService cambioService;

    public CambioProductoController(
            CambioProductoService cambioService) {

        this.cambioService = cambioService;
    }

    @PostMapping("/procesar")
    public ResponseEntity<DevolucionResponse> procesar(
            @PathVariable Long devolucionId,
            Authentication authentication) {

        return ResponseEntity.ok(
            cambioService.procesar(
                devolucionId,
                authentication
            )
        );
    }
}
