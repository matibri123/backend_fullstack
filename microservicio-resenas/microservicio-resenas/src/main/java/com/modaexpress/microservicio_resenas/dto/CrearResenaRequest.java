package com.modaexpress.resenas.dto;

import jakarta.validation.constraints.*;

public record CrearResenaRequest(
    @NotBlank(message = "El código de producto es obligatorio") String productoId,
    @NotNull(message = "El número de boleta es obligatorio") Long boletaId,
    @NotNull @Min(1) @Max(5) Integer calificacion,
    String tallaComprada,
    String calce,
    @NotBlank(message = "El comentario es obligatorio") @Size(max = 1000) String comentario
) {}