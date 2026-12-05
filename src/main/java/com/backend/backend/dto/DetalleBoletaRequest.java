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

    @Size(max = 30, message = "El color no puede superar los 30 caracteres")
    String color,

    @NotNull(message = "La cantidad es obligatoria")
    @Positive(message = "La cantidad debe ser mayor a 0")
    Integer cantidad

) {
    public DetalleBoletaRequest(String productoId, String talla, Integer cantidad) {
        this(productoId, talla, "UNICO", cantidad);
    }
}