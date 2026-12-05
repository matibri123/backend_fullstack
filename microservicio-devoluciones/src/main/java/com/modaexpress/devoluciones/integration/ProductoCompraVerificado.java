package com.modaexpress.devoluciones.integration;

import java.math.BigDecimal;

public record ProductoCompraVerificado(

    Long detallePedidoId,
    String productoId,
    String nombreProducto,
    String talla,
    Integer cantidadComprada,
    BigDecimal precioUnitario

) {
}