package com.modaexpress.devoluciones.integration;

public interface InventarioClient {

    ResultadoReposicion reincorporarProducto(
        Long devolucionId,
        Long detalleDevolucionId,
        String productoId,
        String talla,
        Integer cantidad,
        String claveIdempotencia
    );

    record ResultadoReposicion(

        String referenciaExterna,
        EstadoReposicion estado

    ) {
    }

    enum EstadoReposicion {

        CONFIRMADA,
        RECHAZADA,
        INCIERTA
    }
}