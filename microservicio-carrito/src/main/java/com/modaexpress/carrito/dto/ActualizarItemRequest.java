package com.modaexpress.carrito.dto;
import jakarta.validation.constraints.*;
public record ActualizarItemRequest(@NotBlank String talla, @NotNull @Positive Integer cantidad) {}
