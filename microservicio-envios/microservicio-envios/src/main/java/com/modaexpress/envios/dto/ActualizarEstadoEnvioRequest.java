package com.modaexpress.envios.dto;
import jakarta.validation.constraints.NotBlank;
public record ActualizarEstadoEnvioRequest(@NotBlank String estado) {}
