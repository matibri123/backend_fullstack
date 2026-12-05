package com.modaexpress.devoluciones.controller;

import com.modaexpress.devoluciones.dto.*;
import com.modaexpress.devoluciones.service.*;
import com.modaexpress.devoluciones.exception.AccesoDenegadoException;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/devoluciones")
@PreAuthorize("hasRole('ADMIN')")
public class AdministracionDevolucionesController {

    private final EstadisticasDevolucionesService estadisticasService;
    private final HistorialDevolucionService historialService;
    private final DevolucionService devolucionService;

    public AdministracionDevolucionesController(
            EstadisticasDevolucionesService estadisticasService,
            HistorialDevolucionService historialService,
            DevolucionService devolucionService) {

        this.estadisticasService = estadisticasService;
        this.historialService = historialService;
        this.devolucionService = devolucionService;
    }

    @GetMapping("/estadisticas")
    public ResponseEntity<EstadisticasDevolucionesResponse>
            obtenerEstadisticas(
                Authentication authentication) {

        return ResponseEntity.ok(
            estadisticasService.obtenerEstadisticas(
                authentication
            )
        );
    }

    @GetMapping("/{id}/historial")
    public ResponseEntity<Page<HistorialDevolucionResponse>>
            obtenerHistorial(

            @PathVariable Long id,

            @RequestParam(defaultValue = "0")
            int pagina,

            @RequestParam(defaultValue = "20")
            int tamano,

            Authentication authentication) {

        exigirAdministrador(authentication);

        devolucionService.obtener(
            id,
            authentication
        );

        return ResponseEntity.ok(
            historialService.listar(
                id,
                PaginacionApi.crear(pagina, tamano)
            )
        );
    }

    private void exigirAdministrador(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new AccesoDenegadoException(
                "Usuario no autenticado"
            );
        }

        boolean administrador =
            authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                    "ROLE_ADMIN".equals(
                        authority.getAuthority()
                    )
                );

        if (!administrador) {

            throw new AccesoDenegadoException(
                "Se requieren permisos de administrador"
            );
        }
    }
}
