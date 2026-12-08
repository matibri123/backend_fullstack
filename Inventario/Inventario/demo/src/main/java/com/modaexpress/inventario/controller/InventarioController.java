package com.modaexpress.inventario.controller;

import com.modaexpress.inventario.dto.*;
import com.modaexpress.inventario.service.InventarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventario")
@Tag(name = "Inventario", description = "Gestión de existencias por talla/color, reservas y auditoría de movimientos")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping
    @Operation(summary = "Listar existencias filtrables por producto, talla o color")
    public ResponseEntity<List<InventarioResponse>> listar(
            @RequestParam(required = false) String productoId,
            @RequestParam(required = false) String talla,
            @RequestParam(required = false) String color) {
        return ResponseEntity.ok(inventarioService.listar(productoId, talla, color));
    }

    @GetMapping("/producto/{productoId}")
    @Operation(summary = "Consultar variantes y stock disponible de un producto")
    public ResponseEntity<List<InventarioResponse>> listarPorProducto(@PathVariable String productoId) {
        return ResponseEntity.ok(inventarioService.listarPorProducto(productoId));
    }

    @PostMapping
    @Operation(summary = "Registrar nueva variante de inventario (Solo ADMIN)")
    public ResponseEntity<InventarioResponse> registrar(@Valid @RequestBody InventarioRequest request,
                                                        Authentication auth) {
        String correo = auth != null ? auth.getName() : "ADMIN";
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inventarioService.registrarVariante(request, correo));
    }

    @PatchMapping("/{id}/stock")
    @Operation(summary = "Registrar entrada, salida, ajuste o devolución de stock (Solo ADMIN)")
    public ResponseEntity<InventarioResponse> ajustarStock(@PathVariable Long id,
                                                           @Valid @RequestBody AjusteStockRequest request,
                                                           Authentication auth) {
        String correo = auth != null ? auth.getName() : "ADMIN";
        return ResponseEntity.ok(inventarioService.ajustarStock(id, request, correo));
    }

    @PostMapping("/reservas")
    @Operation(summary = "Reservar unidades temporalmente antes del pago")
    public ResponseEntity<ReservaResponse> reservar(@Valid @RequestBody ReservaRequest request,
                                                    Authentication auth) {
        String correo = auth != null ? auth.getName() : "CLIENTE";
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inventarioService.reservar(request, correo));
    }

    @PostMapping("/reservas/{id}/confirmar")
    @Operation(summary = "Confirmar venta y descontar stock reservado")
    public ResponseEntity<ReservaResponse> confirmar(@PathVariable Long id, Authentication auth) {
        String correo = auth != null ? auth.getName() : "CLIENTE";
        return ResponseEntity.ok(inventarioService.confirmarReserva(id, correo));
    }

    @PostMapping("/reservas/{id}/liberar")
    @Operation(summary = "Liberar reserva y devolver stock disponible")
    public ResponseEntity<ReservaResponse> liberar(@PathVariable Long id, Authentication auth) {
        String correo = auth != null ? auth.getName() : "CLIENTE";
        return ResponseEntity.ok(inventarioService.liberarReserva(id, correo));
    }

    @GetMapping("/alertas")
    @Operation(summary = "Listar variantes con stock disponible menor o igual al stock mínimo")
    public ResponseEntity<List<InventarioResponse>> alertas() {
        return ResponseEntity.ok(inventarioService.obtenerAlertasStockBajo());
    }

    @GetMapping("/movimientos")
    @Operation(summary = "Consultar historial auditable de movimientos de stock")
    public ResponseEntity<List<MovimientoResponse>> movimientos(
            @RequestParam(required = false) Long inventarioId) {
        return ResponseEntity.ok(inventarioService.listarMovimientos(inventarioId));
    }
}