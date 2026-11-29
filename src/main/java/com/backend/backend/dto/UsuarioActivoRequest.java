package com.backend.backend.dto;

import jakarta.validation.constraints.NotNull;

public record UsuarioActivoRequest(

    @NotNull(message = "El estado activo es obligatorio")
    Boolean activo

) {}