package com.modaexpress.auditoria.dto;

import com.modaexpress.auditoria.model.TipoEvento;
import jakarta.validation.constraints.*;

public record EventoRequest(

    @Positive
    Long usuarioId,

    @NotNull(message = "El tipo de evento es obligatorio")
    TipoEvento tipoEvento,

    @NotBlank(message = "El microservicio es obligatorio")
    @Size(max = 80)
    String microservicio,

    @NotBlank(message = "La accion es obligatoria")
    @Size(max = 120)
    String accion,

    @Size(max = 150)
    String recurso,

    @NotBlank(message = "El resultado es obligatorio")
    @Size(max = 50)
    String resultado,

    @Size(max = 45)
    String direccionIp,

    @Size(max = 64)
    String correlationId

) {
}