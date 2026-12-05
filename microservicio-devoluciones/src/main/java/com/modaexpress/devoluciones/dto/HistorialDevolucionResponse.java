package com.modaexpress.devoluciones.dto;

import com.modaexpress.devoluciones.model.HistorialDevolucion;
import com.modaexpress.devoluciones.model.EstadoDevolucion;

import java.time.Instant;

public record HistorialDevolucionResponse(

    Long id,
    Long devolucionId,
    EstadoDevolucion estadoAnterior,
    EstadoDevolucion estadoNuevo,
    String accion,
    String responsable,
    String rolResponsable,
    String observaciones,
    String correlationId,
    Instant fecha

) {

    public static HistorialDevolucionResponse fromEntity(
            HistorialDevolucion historial) {

        return new HistorialDevolucionResponse(

            historial.getId(),
            historial.getDevolucion().getId(),
            historial.getEstadoAnterior(),
            historial.getEstadoNuevo(),
            historial.getAccion(),
            historial.getResponsable(),
            historial.getRolResponsable(),
            historial.getObservaciones(),
            historial.getCorrelationId(),
            historial.getFecha()
        );
    }
}
