package com.modaexpress.pagos.dto;

import com.modaexpress.pagos.model.MetodoPago;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record TarjetaGuardadaRequest(
        @NotNull(message = "El tipo de tarjeta es obligatorio")
        MetodoPago tipoTarjeta,

        @NotBlank(message = "El número de tarjeta es obligatorio")
        String numeroTarjeta,

        @NotBlank(message = "El nombre del titular es obligatorio")
        String titular,

        @NotBlank(message = "La fecha de expiración es obligatoria")
        @Pattern(regexp = "^(0[1-9]|1[0-2])/\\d{2}$", message = "Formato de expiración inválido (use MM/AA)")
        String fechaExpiracion
) {}