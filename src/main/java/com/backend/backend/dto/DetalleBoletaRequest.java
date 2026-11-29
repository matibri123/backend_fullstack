package com.backend.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record DetalleBoletaRequest(

    @NotBlank(message = "El ID del producto es obligatorio")
    String productoId,

    @NotBlank(message = "La talla es obligatoria")
    @Size(max = 10, message = "La talla no puede superar los 10 caracteres")
    String talla,

    @NotNull(message = "La cantidad es obligatoria")
    @Positive(message = "La cantidad debe ser mayor a 0")
    Integer cantidad

) {}