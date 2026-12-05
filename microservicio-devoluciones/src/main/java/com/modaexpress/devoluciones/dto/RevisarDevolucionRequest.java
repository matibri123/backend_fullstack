package com.modaexpress.devoluciones.dto;

import com.modaexpress.devoluciones.model.EstadoDevolucion;

import jakarta.validation.constraints.*;

public record RevisarDevolucionRequest(

    @NotNull
    EstadoDevolucion estado,

    @Size(max = 1000)
    String observaciones

) {
}
