package com.modaexpress.devoluciones.dto;

import com.modaexpress.devoluciones.model.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record DevolucionResponse(

    Long id,
    Long pedidoId,
    String usuarioEmail,
    TipoDevolucion tipoDevolucion,
    MotivoDevolucion motivo,
    String descripcion,
    EstadoDevolucion estado,
    BigDecimal montoTotal,
    boolean compraValidada,
    Instant fechaSolicitud,
    Instant fechaActualizacion,
    Instant fechaResolucion,
    String correlationId,
    List<DetalleDevolucionResponse> detalles

) {

    public static DevolucionResponse fromEntity(
            Devolucion devolucion,
            List<DetalleDevolucionResponse> detalles) {

        return new DevolucionResponse(

            devolucion.getId(),
            devolucion.getPedidoId(),
            devolucion.getUsuarioEmail(),
            devolucion.getTipoDevolucion(),
            devolucion.getMotivo(),
            devolucion.getDescripcion(),
            devolucion.getEstado(),
            devolucion.getMontoTotal(),
            devolucion.isCompraValidada(),
            devolucion.getFechaSolicitud(),
            devolucion.getFechaActualizacion(),
            devolucion.getFechaResolucion(),
            devolucion.getCorrelationId(),
            List.copyOf(detalles)
        );
    }
}
