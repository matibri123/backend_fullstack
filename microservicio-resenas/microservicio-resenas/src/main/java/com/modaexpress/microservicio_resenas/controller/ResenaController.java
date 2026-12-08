package com.modaexpress.resenas.controller;

import com.modaexpress.resenas.dto.*;
import com.modaexpress.resenas.model.Resena;
import com.modaexpress.resenas.service.ResenaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/resenas")
public class ResenaController {

    private final ResenaService resenaService;

    public ResenaController(ResenaService resenaService) {
        this.resenaService = resenaService;
    }

    @GetMapping("/producto/{productoId}")
    public ResumenProductoResenasResponse porProducto(@PathVariable String productoId) {
        return resenaService.obtenerPorProducto(productoId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Resena crear(
            @Valid @RequestBody CrearResenaRequest request,
            Authentication auth,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        return resenaService.crear(request, auth.getName(), authHeader);
    }

    @GetMapping("/mis-resenas")
    public List<Resena> misResenas(Authentication auth) {
        return resenaService.listarMisResenas(auth.getName());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Resena> listarTodas() {
        return resenaService.listarTodas();
    }

    @PatchMapping("/{id}/visibilidad")
    @PreAuthorize("hasRole('ADMIN')")
    public Resena cambiarVisibilidad(@PathVariable Long id, @Valid @RequestBody CambiarVisibilidadRequest request) {
        return resenaService.cambiarVisibilidad(id, request.visible());
    }
}