package com.modaexpress.resenas.dto;

import jakarta.validation.constraints.NotNull;

public record CambiarVisibilidadRequest(@NotNull Boolean visible) {}