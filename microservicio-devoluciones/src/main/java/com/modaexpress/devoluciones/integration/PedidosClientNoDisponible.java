package com.modaexpress.devoluciones.integration;

import com.modaexpress.devoluciones.exception.ServicioExternoNoDisponibleException;

import org.springframework.stereotype.Component;

//@Component
public class PedidosClientNoDisponible implements PedidosClient {

    @Override
    public CompraVerificada consultarCompra(Long pedidoId) {

        throw new ServicioExternoNoDisponibleException(
            "El servicio de pedidos no se encuentra disponible"
        );
    }
}
