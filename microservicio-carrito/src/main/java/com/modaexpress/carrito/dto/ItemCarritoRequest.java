package com.modaexpress.carrito.dto;
import jakarta.validation.constraints.*;
public record ItemCarritoRequest(@NotBlank String productoId, @NotBlank String talla, String color, @NotNull @Positive Integer cantidad) {}
