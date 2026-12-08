// InventarioRequest.java
package com.modaexpress.inventario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record InventarioRequest(
        @NotBlank(message = "El productoId es obligatorio") String productoId,
        @NotBlank(message = "La talla es obligatoria") String talla,
        String color,
        @NotNull(message = "El stock inicial es obligatorio")
        @PositiveOrZero(message = "El stock inicial no puede ser negativo") Integer stockInicial,
        @PositiveOrZero(message = "El stock mínimo no puede ser negativo") Integer stockMinimo
) {}