package com.modaexpress.envios.dto;
import jakarta.validation.constraints.NotBlank;
public record CotizacionRequest(@NotBlank String region, @NotBlank String comuna, String tipoDespacho) {}
