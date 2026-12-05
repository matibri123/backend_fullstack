package com.modaexpress.devoluciones.dto;

import com.modaexpress.devoluciones.model.DetalleDevolucion;
import com.modaexpress.devoluciones.model.EstadoProductoDevuelto;

import java.math.BigDecimal;
import java.time.Instant;

public record DetalleDevolucionResponse(

    Long id,
    Long detallePedidoId,
    String productoId,
    String nombreProducto,
    String tallaOriginal,
    String tallaSolicitada,
    Integer cantidad,
    BigDecimal precioUnitarioValidado,
    BigDecimal montoValidado,
    boolean detalleValidado,
    EstadoProductoDevuelto estadoProducto,
    Instant fechaCreacion,
    Instant fechaActualizacion

) {

    public static DetalleDevolucionResponse fromEntity(
            DetalleDevolucion detalle) {

        return new DetalleDevolucionResponse(

            detalle.getId(),
            detalle.getDetallePedidoId(),
            detalle.getProductoId(),
            detalle.getNombreProducto(),
            detalle.getTallaOriginal(),
            detalle.getTallaSolicitada(),
            detalle.getCantidad(),
            detalle.getPrecioUnitarioValidado(),
            detalle.getMontoValidado(),
            detalle.isDetalleValidado(),
            detalle.getEstadoProducto(),
            detalle.getFechaCreacion(),
            detalle.getFechaActualizacion()
        );
    }
}