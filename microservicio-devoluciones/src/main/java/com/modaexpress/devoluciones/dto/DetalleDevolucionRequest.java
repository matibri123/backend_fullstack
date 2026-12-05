package com.modaexpress.devoluciones.dto;

import jakarta.validation.constraints.*;

public record DetalleDevolucionRequest(

    @NotNull
    @Positive
    Long detallePedidoId,

    @NotNull
    @Positive
    Integer cantidad,

    @Size(max = 30)
    String tallaSolicitada

) {
}
