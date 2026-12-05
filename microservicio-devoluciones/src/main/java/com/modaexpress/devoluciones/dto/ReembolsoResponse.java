package com.modaexpress.devoluciones.dto;

import com.modaexpress.devoluciones.model.Reembolso;
import com.modaexpress.devoluciones.model.EstadoReembolso;

import java.math.BigDecimal;
import java.time.Instant;

public record ReembolsoResponse(

    Long id,
    Long devolucionId,
    Long pagoId,
    BigDecimal monto,
    String moneda,
    EstadoReembolso estado,
    Instant fechaCreacion,
    Instant fechaActualizacion,
    Instant fechaCompletado

) {

    public static ReembolsoResponse fromEntity(
            Reembolso reembolso) {

        return new ReembolsoResponse(

            reembolso.getId(),
            reembolso.getDevolucion().getId(),
            reembolso.getPagoId(),
            reembolso.getMonto(),
            reembolso.getMoneda(),
            reembolso.getEstado(),
            reembolso.getFechaCreacion(),
            reembolso.getFechaActualizacion(),
            reembolso.getFechaCompletado()
        );
    }
}
