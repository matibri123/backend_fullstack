package com.backend.backend.dto;

import com.backend.backend.model.EstadoBoleta;
import jakarta.validation.constraints.NotNull;

public record EstadoBoletaRequest(

    @NotNull(message = "El estado de la boleta es obligatorio")
    EstadoBoleta estado

) {}