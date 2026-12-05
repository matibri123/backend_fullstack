package com.modaexpress.devoluciones.integration;

import com.modaexpress.devoluciones.exception.ServicioExternoNoDisponibleException;

import org.springframework.stereotype.Component;

import java.util.List;

//@Component
public class CambiosClientNoDisponible implements CambiosClient {

    @Override
    public ResultadoCambio procesarCambio(
            Long devolucionId,
            Long pedidoId,
            List<ProductoCambio> productos,
            String claveIdempotencia) {

        throw new ServicioExternoNoDisponibleException(
            "Servicio de cambios no conectado"
        );
    }
}
