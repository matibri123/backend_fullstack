package com.modaexpress.devoluciones.integration;

import java.math.BigDecimal;

public interface PagosClient {

    PagoVerificado consultarPago(Long pagoId);

    ResultadoReembolso ejecutarReembolso(
        Long pagoId,
        BigDecimal monto,
        String moneda,
        String claveIdempotencia
    );

    ResultadoReembolso consultarResultado(
        Long pagoId,
        String claveIdempotencia
    );

    record PagoVerificado(

        Long pagoId,
        Long pedidoId,
        boolean pagado,
        BigDecimal montoOriginal,
        BigDecimal montoDisponible,
        String moneda

    ) {
    }

    record ResultadoReembolso(

        String referenciaExterna,
        EstadoOperacion estado,
        BigDecimal monto,
        String moneda

    ) {
    }

    enum EstadoOperacion {

        CONFIRMADA,
        RECHAZADA,
        PENDIENTE,
        INCIERTA
    }
}
