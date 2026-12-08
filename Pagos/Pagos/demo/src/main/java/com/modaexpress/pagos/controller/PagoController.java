package com.modaexpress.pagos.controller;

import com.modaexpress.pagos.dto.PagoRequest;
import com.modaexpress.pagos.dto.PagoResponse;
import com.modaexpress.pagos.dto.ReembolsoRequest;
import com.modaexpress.pagos.dto.ResumenPagosResponse;
import com.modaexpress.pagos.model.EstadoPago;
import com.modaexpress.pagos.model.MetodoPago;
import com.modaexpress.pagos.service.PagoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pagos")
@Tag(name = "Pagos", description = "Procesamiento de pagos, comprobantes y reembolsos")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @PostMapping("/procesar")
    @Operation(summary = "Procesar y autorizar un pago")
    public ResponseEntity<PagoResponse> procesar(@Valid @RequestBody PagoRequest request,
                                                 Authentication auth) {
        PagoResponse respuesta = pagoService.procesarPago(request, auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @PatchMapping("/{id}/boleta/{boletaId}")
    @Operation(summary = "Vincular un pago aprobado con su boleta generada")
    public ResponseEntity<PagoResponse> asociarBoleta(@PathVariable Long id,
                                                      @PathVariable Long boletaId,
                                                      Authentication auth) {
        return ResponseEntity.ok(
                pagoService.asociarBoleta(id, boletaId, auth.getName(), tieneRol(auth, "ROLE_ADMIN"))
        );
    }

    @PostMapping("/{id}/reembolsar")
    @Operation(summary = "Reembolsar un pago por su ID")
    public ResponseEntity<PagoResponse> reembolsarPorId(@PathVariable Long id,
                                                        @RequestBody(required = false) ReembolsoRequest request,
                                                        Authentication auth) {
        String motivo = request != null ? request.motivo() : null;
        return ResponseEntity.ok(
                pagoService.reembolsarPorId(id, motivo, auth.getName(), tieneRol(auth, "ROLE_ADMIN"))
        );
    }

    @PostMapping("/boleta/{boletaId}/reembolsar")
    @Operation(summary = "Reembolsar el pago asociado a una boleta")
    public ResponseEntity<PagoResponse> reembolsarPorBoleta(@PathVariable Long boletaId,
                                                            @RequestBody(required = false) ReembolsoRequest request,
                                                            Authentication auth) {
        String motivo = request != null ? request.motivo() : null;
        return ResponseEntity.ok(
                pagoService.reembolsarPorBoleta(boletaId, motivo, auth.getName(), tieneRol(auth, "ROLE_ADMIN"))
        );
    }

    @GetMapping("/mis-pagos")
    @Operation(summary = "Listar historial de pagos del usuario autenticado")
    public ResponseEntity<List<PagoResponse>> misPagos(Authentication auth) {
        return ResponseEntity.ok(pagoService.listarMisPagos(auth.getName()));
    }

    @GetMapping("/boleta/{boletaId}")
    @Operation(summary = "Obtener comprobante de pago de una boleta")
    public ResponseEntity<PagoResponse> buscarPorBoleta(@PathVariable Long boletaId,
                                                        Authentication auth) {
        boolean esStaff = tieneRol(auth, "ROLE_ADMIN") || tieneRol(auth, "ROLE_VENDEDOR");
        return ResponseEntity.ok(pagoService.buscarPorBoleta(boletaId, auth.getName(), esStaff));
    }

    @GetMapping
    @Operation(summary = "Listar todas las transacciones (ADMIN o VENDEDOR)")
    public ResponseEntity<List<PagoResponse>> listarTodos(
            @RequestParam(required = false) EstadoPago estado,
            @RequestParam(required = false) MetodoPago metodoPago) {
        return ResponseEntity.ok(pagoService.listarTodos(estado, metodoPago));
    }

    @GetMapping("/resumen")
    @Operation(summary = "Obtener resumen financiero de pagos (ADMIN o VENDEDOR)")
    public ResponseEntity<ResumenPagosResponse> resumen() {
        return ResponseEntity.ok(pagoService.obtenerResumen());
    }

    private boolean tieneRol(Authentication auth, String rol) {
        if (auth == null) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equalsIgnoreCase(rol));
    }

    @GetMapping("/tarjetas")
    @Operation(summary = "Listar tarjetas guardadas de la cuenta del usuario")
    public ResponseEntity<List<com.modaexpress.pagos.dto.TarjetaGuardadaResponse>> listarTarjetas(Authentication auth) {
        return ResponseEntity.ok(pagoService.listarTarjetasUsuario(auth.getName()));
    }

    @PostMapping("/tarjetas")
    @Operation(summary = "Guardar una tarjeta de crédito o débito en la cuenta del usuario")
    public ResponseEntity<com.modaexpress.pagos.dto.TarjetaGuardadaResponse> guardarTarjeta(
            @Valid @RequestBody com.modaexpress.pagos.dto.TarjetaGuardadaRequest request,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pagoService.guardarTarjetaUsuario(request, auth.getName()));
    }

    @DeleteMapping("/tarjetas/{id}")
    @Operation(summary = "Eliminar una tarjeta guardada del usuario")
    public ResponseEntity<Void> eliminarTarjeta(@PathVariable Long id, Authentication auth) {
        pagoService.eliminarTarjetaUsuario(id, auth.getName());
        return ResponseEntity.noContent().build();
    }
}