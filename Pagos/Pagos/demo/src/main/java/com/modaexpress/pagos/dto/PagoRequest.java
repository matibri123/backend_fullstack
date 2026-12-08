package com.modaexpress.pagos.dto;

import com.modaexpress.pagos.model.MetodoPago;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PagoRequest(
        Long boletaId,
        String referenciaOrden,
        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor a 0") Integer monto,
        @NotNull(message = "El método de pago es obligatorio") MetodoPago metodoPago,
        @Size(max = 4, message = "Solo se permiten los últimos 4 dígitos") String ultimosDigitos,
        @Size(max = 4, message = "El CVV no puede superar los 4 dígitos") String cvv,
        Boolean forzarRechazo
) {
    public PagoRequest(Long boletaId, String referenciaOrden, Integer monto, MetodoPago metodoPago, String ultimosDigitos, Boolean forzarRechazo) {
        this(boletaId, referenciaOrden, monto, metodoPago, ultimosDigitos, null, forzarRechazo);
    }
}