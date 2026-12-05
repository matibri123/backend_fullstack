package com.modaexpress.devoluciones.dto;

import com.modaexpress.devoluciones.model.TipoDevolucion;
import com.modaexpress.devoluciones.model.MotivoDevolucion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record CrearDevolucionRequest(

    @NotNull
    @Positive
    Long pedidoId,

    @NotNull
    TipoDevolucion tipoDevolucion,

    @NotNull
    MotivoDevolucion motivo,

    @Size(max = 1000)
    String descripcion,

    @NotEmpty
    @Size(max = 50)
    List<@NotNull @Valid DetalleDevolucionRequest> detalles

) {
}
