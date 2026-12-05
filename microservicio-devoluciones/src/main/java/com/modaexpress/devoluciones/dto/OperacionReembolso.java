package com.modaexpress.devoluciones.dto;

import java.math.BigDecimal;

public record OperacionReembolso(

    Long reembolsoId,

    Long devolucionId,

    Long pagoId,

    BigDecimal monto,

    String moneda,

    String claveIdempotencia

) {
}
