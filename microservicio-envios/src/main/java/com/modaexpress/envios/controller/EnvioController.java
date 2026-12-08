package com.modaexpress.envios.controller;

import com.modaexpress.envios.dto.*;
import com.modaexpress.envios.model.Envio;
import com.modaexpress.envios.service.EnvioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/envios")
public class EnvioController {
    private final EnvioService envioService;

    public EnvioController(EnvioService envioService) { this.envioService = envioService; }

    @PostMapping("/cotizar")
    public CotizacionResponse cotizar(@Valid @RequestBody CotizacionRequest request) { return envioService.cotizar(request); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Envio crear(@Valid @RequestBody CrearEnvioRequest request, Authentication auth) { return envioService.crear(request, auth.getName()); }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    public List<Envio> listarTodos() { return envioService.listarTodos(); }

    @GetMapping("/mis-envios")
    public List<Envio> listarMisEnvios(Authentication auth) { return envioService.listarMisEnvios(auth.getName()); }

    @GetMapping("/seguimiento/{codigo}")
    public Envio seguimiento(@PathVariable String codigo) { return envioService.buscarPorCodigo(codigo); }

    @GetMapping("/boleta/{boletaId}")
    public Envio porBoleta(@PathVariable Long boletaId) { return envioService.buscarPorBoleta(boletaId); }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    public Envio actualizarEstado(@PathVariable Long id, @Valid @RequestBody ActualizarEstadoEnvioRequest request) {
        return envioService.actualizarEstado(id, request.estado());
    }
}
