package com.modaexpress.devoluciones.dto;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(

    Instant timestamp,
    int status,
    String error,
    String codigo,
    String mensaje,
    String path,
    String identificadorError,
    Map<String, String> detalles

) {
}
