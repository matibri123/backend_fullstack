// MovimientoResponse.java
package com.modaexpress.inventario.dto;

import com.modaexpress.inventario.model.MovimientoStock;
import com.modaexpress.inventario.model.TipoMovimiento;
import java.time.LocalDateTime;

public record MovimientoResponse(
        Long id,
        Long inventarioId,
        String productoId,
        String talla,
        String color,
        TipoMovimiento tipo,
        Integer cantidad,
        Integer stockAnterior,
        Integer stockNuevo,
        String motivo,
        String usuarioCorreo,
        LocalDateTime fecha
) {
    public static MovimientoResponse fromEntity(MovimientoStock m) {
        return new MovimientoResponse(
                m.getId(),
                m.getInventario().getId(),
                m.getInventario().getProductoId(),
                m.getInventario().getTalla(),
                m.getInventario().getColor(),
                m.getTipo(),
                m.getCantidad(),
                m.getStockAnterior(),
                m.getStockNuevo(),
                m.getMotivo(),
                m.getUsuarioCorreo(),
                m.getFecha()
        );
    }
}