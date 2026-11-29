package com.backend.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductoRequest(

    @NotBlank(message = "El código del producto es obligatorio")
    @Size(max = 20, message = "El código no puede superar los 20 caracteres")
    String id,

    @NotBlank(message = "El nombre del producto es obligatorio")
    String nombre,

    @NotNull(message = "La categoría es obligatoria")
    Long categoriaId,

    @NotBlank(message = "La ruta o URL de la imagen es obligatoria")
    String imagen,

    @NotNull(message = "El precio es obligatorio")
    @Positive(message = "El precio debe ser mayor a 0")
    Integer precio,

    @NotNull(message = "El stock es obligatorio")
    @PositiveOrZero(message = "El stock no puede ser negativo")
    Integer stock,

    @Size(max = 1000, message = "La descripción no puede superar los 1000 caracteres")
    String descripcion

) {}