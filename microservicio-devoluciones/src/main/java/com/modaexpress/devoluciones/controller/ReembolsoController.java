package com.modaexpress.devoluciones.controller;

import com.modaexpress.devoluciones.dto.ReembolsoResponse;
import com.modaexpress.devoluciones.service.ReembolsoService;
import com.modaexpress.devoluciones.service.ProcesamientoReembolsoService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/devoluciones/{devolucionId}/reembolso")
public class ReembolsoController {

    private final ReembolsoService reembolsoService;

    private final ProcesamientoReembolsoService
        procesamientoService;

    public ReembolsoController(
            ReembolsoService reembolsoService,
            ProcesamientoReembolsoService procesamientoService) {

        this.reembolsoService = reembolsoService;
        this.procesamientoService = procesamientoService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ReembolsoResponse> autorizar(
            @PathVariable Long devolucionId,
            Authentication authentication) {

        return ResponseEntity.ok(
            reembolsoService.autorizar(
                devolucionId,
                authentication
            )
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    public ResponseEntity<ReembolsoResponse> obtener(
            @PathVariable Long devolucionId,
            Authentication authentication) {

        return ResponseEntity.ok(
            reembolsoService.obtenerPorDevolucion(
                devolucionId,
                authentication
            )
        );
    }

    @PostMapping("/ejecutar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ReembolsoResponse> ejecutar(
            @PathVariable Long devolucionId,
            Authentication authentication) {

        return ResponseEntity.ok(
            procesamientoService.ejecutar(
                devolucionId,
                authentication
            )
        );
    }

    @PostMapping("/conciliar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ReembolsoResponse> conciliar(
            @PathVariable Long devolucionId,
            Authentication authentication) {

        return ResponseEntity.ok(
            procesamientoService.conciliar(
                devolucionId,
                authentication
            )
        );
    }
}
