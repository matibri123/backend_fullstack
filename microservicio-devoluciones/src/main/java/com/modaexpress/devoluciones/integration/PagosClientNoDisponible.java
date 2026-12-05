package com.modaexpress.devoluciones.integration;

import com.modaexpress.devoluciones.exception.ServicioExternoNoDisponibleException;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

//@Component
public class PagosClientNoDisponible implements PagosClient {

    @Override
    public PagoVerificado consultarPago(Long pagoId) {

        throw noDisponible();
    }

    @Override
    public ResultadoReembolso ejecutarReembolso(
            Long pagoId,
            BigDecimal monto,
            String moneda,
            String claveIdempotencia) {

        throw noDisponible();
    }

    @Override
    public ResultadoReembolso consultarResultado(
            Long pagoId,
            String claveIdempotencia) {

        throw noDisponible();
    }

    private ServicioExternoNoDisponibleException
            noDisponible() {

        return new ServicioExternoNoDisponibleException(
            "El servicio de pagos no se encuentra disponible"
        );
    }
}
