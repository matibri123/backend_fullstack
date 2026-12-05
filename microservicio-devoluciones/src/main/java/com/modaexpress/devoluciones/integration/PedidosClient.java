package com.modaexpress.devoluciones.integration;

public interface PedidosClient {

    CompraVerificada consultarCompra(Long pedidoId);
}