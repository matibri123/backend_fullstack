package com.modaexpress.auditoria.dto;

import com.modaexpress.auditoria.model.EstadoAlerta;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RevisarAlertaRequest(

    @NotNull(message = "El estado es obligatorio")
    EstadoAlerta estado,

    @Size(
        max = 500,
        message = "Las observaciones no pueden superar 500 caracteres"
    )
    String observaciones

) {
}