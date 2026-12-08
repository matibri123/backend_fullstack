package com.modaexpress.resenas.dto;

import java.util.List;

public record BoletaExternaDto(
    Long id,
    String usuarioCorreo,
    String usuarioNombre,
    String estado,
    List<DetalleBoletaExternoDto> detalles
) {}