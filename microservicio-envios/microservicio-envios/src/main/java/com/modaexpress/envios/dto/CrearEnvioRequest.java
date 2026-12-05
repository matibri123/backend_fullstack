package com.modaexpress.envios.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
public record CrearEnvioRequest(@NotNull Long boletaId, @NotBlank String direccion, @NotBlank String comuna, @NotBlank String region, String tipoDespacho) {}
