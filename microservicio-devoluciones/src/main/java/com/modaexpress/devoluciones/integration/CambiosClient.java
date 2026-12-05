package com.modaexpress.devoluciones.integration;

import java.util.List;

public interface CambiosClient {

    ResultadoCambio procesarCambio(
        Long devolucionId,
        Long pedidoId,
        List<ProductoCambio> productos,
        String claveIdempotencia
    );

    record ProductoCambio(
        Long detalleId,
        String productoId,
        String tallaSolicitada,
        Integer cantidad
    ) {
    }

    record ResultadoCambio(
        String referenciaExterna,
        EstadoCambio estado
    ) {
    }

    enum EstadoCambio {
        CONFIRMADO,
        RECHAZADO,
        PENDIENTE,
        INCIERTO
    }
}