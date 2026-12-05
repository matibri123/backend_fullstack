package com.modaexpress.devoluciones.integration;

import com.modaexpress.devoluciones.exception.ServicioExternoNoDisponibleException;

import org.springframework.stereotype.Component;

//@Component
public class InventarioClientNoDisponible
        implements InventarioClient {

    @Override
    public ResultadoReposicion reincorporarProducto(
            Long devolucionId,
            Long detalleDevolucionId,
            String productoId,
            String talla,
            Integer cantidad,
            String claveIdempotencia) {

        throw new ServicioExternoNoDisponibleException(
            "El servicio de inventario no se encuentra disponible"
        );
    }
}