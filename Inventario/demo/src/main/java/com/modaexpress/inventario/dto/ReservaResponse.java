// ReservaResponse.java
package com.modaexpress.inventario.dto;

import com.modaexpress.inventario.model.EstadoReserva;
import com.modaexpress.inventario.model.ReservaStock;
import java.time.LocalDateTime;
import java.util.List;

public record ReservaResponse(
        Long id,
        String referenciaOrden,
        String usuarioCorreo,
        EstadoReserva estado,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaExpiracion,
        List<ItemReservado> items
) {
    public record ItemReservado(Long inventarioId, String productoId, String talla, String color, Integer cantidad) {}

    public static ReservaResponse fromEntity(ReservaStock r) {
        List<ItemReservado> items = r.getDetalles().stream()
                .map(d -> new ItemReservado(
                        d.getInventario().getId(),
                        d.getInventario().getProductoId(),
                        d.getInventario().getTalla(),
                        d.getInventario().getColor(),
                        d.getCantidad()
                ))
                .toList();

        return new ReservaResponse(
                r.getId(),
                r.getReferenciaOrden(),
                r.getUsuarioCorreo(),
                r.getEstado(),
                r.getFechaCreacion(),
                r.getFechaExpiracion(),
                items
        );
    }
}