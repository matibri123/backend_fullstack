package com.modaexpress.devoluciones.integration;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CompraVerificada(

    Long pedidoId,
    String usuarioEmail,
    Long pagoId,
    boolean pagada,
    boolean entregada,
    Instant fechaEntrega,
    BigDecimal montoPagado,
    String moneda,
    List<ProductoCompraVerificado> productos

) {
}
