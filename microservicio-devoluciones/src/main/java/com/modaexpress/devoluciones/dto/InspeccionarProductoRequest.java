package com.modaexpress.devoluciones.dto;

import com.modaexpress.devoluciones.model.EstadoProductoDevuelto;

import jakarta.validation.constraints.*;

public record InspeccionarProductoRequest(

    @NotNull
    EstadoProductoDevuelto estadoProducto,

    @Size(max = 1000)
    String observaciones

) {
}
