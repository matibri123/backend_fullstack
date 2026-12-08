package com.modaexpress.cupones.dto;
import jakarta.validation.constraints.*;
public record ValidarCuponRequest(
    @NotBlank(message = "El codigo del cupon es obligatorio") String codigo,
    @NotNull(message = "El subtotal es obligatorio") @PositiveOrZero Integer subtotal
) {}