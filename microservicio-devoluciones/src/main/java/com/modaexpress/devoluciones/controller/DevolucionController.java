package com.modaexpress.devoluciones.controller;

import com.modaexpress.devoluciones.dto.*;
import com.modaexpress.devoluciones.model.EstadoDevolucion;
import com.modaexpress.devoluciones.service.DevolucionService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/devoluciones")
public class DevolucionController {

    private final DevolucionService devolucionService;

    public DevolucionController(
            DevolucionService devolucionService) {

        this.devolucionService = devolucionService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CLIENTE')")
    public ResponseEntity<DevolucionResponse> crear(
            @Valid @RequestBody CrearDevolucionRequest request,
            Authentication authentication) {

        DevolucionResponse respuesta =
            devolucionService.crear(
                request,
                authentication
            );

        URI ubicacion = URI.create(
            "/api/v1/devoluciones/" + respuesta.id()
        );

        return ResponseEntity
            .created(ubicacion)
            .body(respuesta);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    public ResponseEntity<DevolucionResponse> obtener(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
            devolucionService.obtener(
                id,
                authentication
            )
        );
    }

    @GetMapping("/mis-devoluciones")
    @PreAuthorize("hasRole('CLIENTE')")
    public ResponseEntity<Page<DevolucionResponse>>
            listarMisDevoluciones(

            @RequestParam(required = false)
            EstadoDevolucion estado,

            @RequestParam(defaultValue = "0")
            int pagina,

            @RequestParam(defaultValue = "20")
            int tamano,

            Authentication authentication) {

        return ResponseEntity.ok(
            devolucionService.listarMisDevoluciones(
                authentication,
                estado,
                PaginacionApi.crear(pagina, tamano)
            )
        );
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<DevolucionResponse>>
            listarTodas(

            @RequestParam(required = false)
            EstadoDevolucion estado,

            @RequestParam(defaultValue = "0")
            int pagina,

            @RequestParam(defaultValue = "20")
            int tamano,

            Authentication authentication) {

        return ResponseEntity.ok(
            devolucionService.listarTodas(
                authentication,
                estado,
                PaginacionApi.crear(pagina, tamano)
            )
        );
    }

    @PatchMapping("/{id}/revision")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DevolucionResponse> revisar(
            @PathVariable Long id,
            @Valid @RequestBody RevisarDevolucionRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
            devolucionService.revisar(
                id,
                request,
                authentication
            )
        );
    }

    @PatchMapping("/{id}/cancelacion")
    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    public ResponseEntity<DevolucionResponse> cancelar(
            @PathVariable Long id,
            @Valid @RequestBody CancelarDevolucionRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
            devolucionService.cancelar(
                id,
                request,
                authentication
            )
        );
    }
}
