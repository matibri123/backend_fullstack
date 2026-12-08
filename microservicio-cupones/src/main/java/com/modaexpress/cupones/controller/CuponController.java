package com.modaexpress.cupones.controller;
import com.modaexpress.cupones.dto.*;
import com.modaexpress.cupones.model.Cupon;
import com.modaexpress.cupones.service.CuponService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/cupones")
public class CuponController {
    private final CuponService cuponService;
    public CuponController(CuponService cuponService) { this.cuponService = cuponService; }

    @GetMapping
    public ResponseEntity<List<Cupon>> listarTodos() { return ResponseEntity.ok(cuponService.listarTodos()); }

    @GetMapping("/vigentes")
    public ResponseEntity<List<Cupon>> listarVigentes() { return ResponseEntity.ok(cuponService.listarVigentes()); }

    @PostMapping
    public ResponseEntity<Cupon> crear(@Valid @RequestBody Cupon cupon) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cuponService.crear(cupon));
    }

    @PatchMapping("/{id}/activo")
    public ResponseEntity<Cupon> cambiarEstado(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(cuponService.cambiarEstado(id, Boolean.TRUE.equals(body.get("activo"))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        cuponService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/validar")
    public ResponseEntity<ValidarCuponResponse> validar(@Valid @RequestBody ValidarCuponRequest request) {
        return ResponseEntity.ok(cuponService.validar(request));
    }

    @PostMapping("/canjear")
    public ResponseEntity<ValidarCuponResponse> canjear(@Valid @RequestBody ValidarCuponRequest request) {
        return ResponseEntity.ok(cuponService.canjear(request));
    }
}