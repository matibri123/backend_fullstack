// DetalleReservaRequest.java
package com.modaexpress.inventario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DetalleReservaRequest(
        @NotBlank(message = "El productoId es obligatorio") String productoId,
        @NotBlank(message = "La talla es obligatoria") String talla,
        String color,
        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor a 0") Integer cantidad
) {}