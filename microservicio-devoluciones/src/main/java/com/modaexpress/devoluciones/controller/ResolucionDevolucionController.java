package com.modaexpress.devoluciones.controller;

import com.modaexpress.devoluciones.dto.DetalleDevolucionResponse;
import com.modaexpress.devoluciones.dto.DevolucionResponse;
import com.modaexpress.devoluciones.service.ReposicionProductoService;
import com.modaexpress.devoluciones.service.FinalizacionDevolucionService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/devoluciones/{devolucionId}")
@PreAuthorize("hasRole('ADMIN')")
public class ResolucionDevolucionController {

    private final ReposicionProductoService reposicionService;
    private final FinalizacionDevolucionService finalizacionService;

    public ResolucionDevolucionController(
            ReposicionProductoService reposicionService,
            FinalizacionDevolucionService finalizacionService) {

        this.reposicionService = reposicionService;
        this.finalizacionService = finalizacionService;
    }

    @PostMapping("/detalles/{detalleId}/reposicion")
    public ResponseEntity<DetalleDevolucionResponse> reincorporar(
            @PathVariable Long devolucionId,
            @PathVariable Long detalleId,
            Authentication authentication) {

        return ResponseEntity.ok(
            reposicionService.reincorporar(
                devolucionId,
                detalleId,
                authentication
            )
        );
    }

    @PostMapping("/finalizar")
    public ResponseEntity<DevolucionResponse> finalizar(
            @PathVariable Long devolucionId,
            Authentication authentication) {

        return ResponseEntity.ok(
            finalizacionService.finalizar(
                devolucionId,
                authentication
            )
        );
    }
}
