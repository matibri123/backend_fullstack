package com.modaexpress.devoluciones.dto;

import com.modaexpress.devoluciones.model.EstadoDevolucion;
import com.modaexpress.devoluciones.model.EstadoReembolso;

import java.math.BigDecimal;
import java.util.Map;

public record EstadisticasDevolucionesResponse(

    long totalDevoluciones,
    long solicitadas,
    long enRevision,
    long aprobadas,
    long rechazadas,
    long productosRecibidos,
    long enProcesamiento,
    long finalizadas,
    long canceladas,
    long reembolsosPendientes,
    long reembolsosCompletados,
    long reembolsosFallidos,
    long reembolsosEnConciliacion,
    BigDecimal montoTotalReembolsado,
    Map<EstadoDevolucion, Long> devolucionesPorEstado,
    Map<EstadoReembolso, Long> reembolsosPorEstado

) {
}
