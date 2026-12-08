package com.modaexpress.soporte.controller;

import com.modaexpress.soporte.model.TicketSoporte;
import com.modaexpress.soporte.repository.TicketSoporteRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/soporte")
public class TicketSoporteController {

    private final TicketSoporteRepository repo;

    public TicketSoporteController(TicketSoporteRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<TicketSoporte> listarTodos() {
        return repo.findAllByOrderByFechaCreacionDesc();
    }

    @GetMapping("/mis-tickets")
    public List<TicketSoporte> listarPorUsuario(@RequestParam String email) {
        return repo.findByUsuarioEmailOrderByFechaCreacionDesc(email.trim());
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody TicketSoporte ticket) {
        if (ticket.getUsuarioEmail() == null || ticket.getUsuarioEmail().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "El correo del usuario es obligatorio."));
        }
        if (ticket.getAsunto() == null || ticket.getAsunto().isBlank() ||
            ticket.getDescripcion() == null || ticket.getDescripcion().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Completa el asunto y la descripción del ticket."));
        }
        String codigo = "TCK-" + ThreadLocalRandom.current().nextInt(1000, 9999);
        ticket.setCodigo(codigo);
        ticket.setEstado("ABIERTO");
        TicketSoporte guardado = repo.save(ticket);
        return ResponseEntity.ok(guardado);
    }

    @PutMapping("/{id}/responder")
    public ResponseEntity<?> responder(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return repo.findById(id).map(t -> {
            if (body.containsKey("respuestaAdmin")) {
                t.setRespuestaAdmin(body.get("respuestaAdmin"));
            }
            if (body.containsKey("estado") && !body.get("estado").isBlank()) {
                t.setEstado(body.get("estado").toUpperCase());
            } else {
                t.setEstado("RESUELTO");
            }
            return ResponseEntity.ok((Object) repo.save(t));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/cerrar")
    public ResponseEntity<?> cerrar(@PathVariable Long id) {
        return repo.findById(id).map(t -> {
            t.setEstado("CERRADO");
            return ResponseEntity.ok((Object) repo.save(t));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        repo.deleteById(id);
        return ResponseEntity.ok(Map.of("deleted", true));
    }
}
