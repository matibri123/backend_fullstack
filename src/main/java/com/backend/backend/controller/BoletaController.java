package com.backend.backend.controller;

import com.backend.backend.dto.BoletaRequest;
import com.backend.backend.dto.BoletaResponse;
import com.backend.backend.dto.EstadoBoletaRequest;
import com.backend.backend.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boletas")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Boletas y Órdenes", description = "Generación de compras, descuento de stock y seguimiento de pedidos")
public class BoletaController {

    private final BoletaService boletaService;

    public BoletaController(BoletaService boletaService) {
        this.boletaService = boletaService;
    }

    @Operation(summary = "Crear boleta (comprar)", description = "Valida stock, descuenta inventario y calcula totales en el servidor (CLIENTE y ADMIN)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Compra procesada y boleta generada"),
        @ApiResponse(responseCode = "400", description = "Solicitud vacía o cantidad inválida"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado para comprar (ej. VENDEDOR)"),
        @ApiResponse(responseCode = "404", description = "Producto no encontrado"),
        @ApiResponse(responseCode = "409", description = "Stock insuficiente para uno de los productos")
    })
    @PostMapping
    public ResponseEntity<BoletaResponse> crear(
            @Valid @RequestBody BoletaRequest request,
            Authentication authentication) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(boletaService.crear(request, authentication.getName()));
    }

    @Operation(summary = "Listar mis boletas", description = "Obtiene el historial de compras del usuario autenticado")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Historial obtenido"),
        @ApiResponse(responseCode = "401", description = "No autenticado")
    })
    @GetMapping("/mis-boletas")
    public ResponseEntity<List<BoletaResponse>> listarMisBoletas(Authentication authentication) {
        return ResponseEntity.ok(boletaService.listarMisBoletas(authentication.getName()));
    }

    @Operation(summary = "Listar todas las boletas", description = "Lista todas las órdenes del sistema (ADMIN y VENDEDOR)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de órdenes obtenido"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Sin permisos (CLIENTE no puede ver órdenes globales)")
    })
    @GetMapping
    public ResponseEntity<List<BoletaResponse>> listarTodas() {
        return ResponseEntity.ok(boletaService.listarTodas());
    }

    @Operation(summary = "Obtener detalle de boleta", description = "ADMIN y VENDEDOR ven cualquiera; CLIENTE solo sus propias boletas")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Detalle de boleta obtenido"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "No tienes permiso para ver esta boleta"),
        @ApiResponse(responseCode = "404", description = "Boleta no encontrada")
    })
    @GetMapping("/{id}")
    public ResponseEntity<BoletaResponse> buscarPorId(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(boletaService.buscarPorId(id, authentication.getName()));
    }

    @Operation(summary = "Actualizar estado de boleta", description = "Cambia el estado de la orden. Si pasa a CANCELADA, repone el stock (solo ADMIN)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estado actualizado"),
        @ApiResponse(responseCode = "400", description = "Estado inválido"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Sin permisos de ADMIN"),
        @ApiResponse(responseCode = "404", description = "Boleta no encontrada"),
        @ApiResponse(responseCode = "409", description = "Transición de estado no permitida")
    })
    @PatchMapping("/{id}/estado")
    public ResponseEntity<BoletaResponse> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoBoletaRequest request) {
        return ResponseEntity.ok(boletaService.cambiarEstado(id, request.estado()));
    }

    @Operation(summary = "Eliminar boleta", description = "Elimina una boleta y repone su stock si no estaba cancelada (solo ADMIN)")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Boleta eliminada"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Sin permisos de ADMIN"),
        @ApiResponse(responseCode = "404", description = "Boleta no encontrada")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        boletaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/devolver")
    public ResponseEntity<?> devolverCompra(@PathVariable Long id, org.springframework.security.core.Authentication auth) {
        boolean esAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(boletaService.devolverBoleta(id, auth.getName(), esAdmin));
    }

    @GetMapping("/reporte")
    public ResponseEntity<java.util.Map<String, Object>> obtenerReporteVentas() {
        return ResponseEntity.ok(boletaService.generarReporteVentas());
    }
}