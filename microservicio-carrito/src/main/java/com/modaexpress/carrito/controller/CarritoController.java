package com.modaexpress.carrito.controller;
import com.modaexpress.carrito.dto.*;
import com.modaexpress.carrito.service.CarritoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/carrito") @Tag(name = "Carrito")
public class CarritoController {
    private final CarritoService service;
    public CarritoController(CarritoService service) { this.service = service; }
    @GetMapping public ResponseEntity<CarritoResponse> obtener(Authentication a) { return ResponseEntity.ok(service.obtenerCarrito(a.getName())); }
    @PostMapping("/items") public ResponseEntity<CarritoResponse> agregar(@Valid @RequestBody ItemCarritoRequest r, Authentication a) { return ResponseEntity.status(HttpStatus.CREATED).body(service.agregarItem(a.getName(), r)); }
    @PutMapping("/items/{id}") public ResponseEntity<CarritoResponse> actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarItemRequest r, Authentication a) { return ResponseEntity.ok(service.actualizarItem(a.getName(), id, r)); }
    @DeleteMapping("/items/{id}") public ResponseEntity<CarritoResponse> eliminar(@PathVariable Long id, Authentication a) { return ResponseEntity.ok(service.eliminarItem(a.getName(), id)); }
    @DeleteMapping public ResponseEntity<Void> vaciar(Authentication a) { service.vaciarCarrito(a.getName()); return ResponseEntity.noContent().build(); }
}
