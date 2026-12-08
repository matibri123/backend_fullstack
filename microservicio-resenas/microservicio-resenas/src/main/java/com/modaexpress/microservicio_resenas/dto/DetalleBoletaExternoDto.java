package com.modaexpress.resenas.dto;

public record DetalleBoletaExternoDto(
    Long id,
    String productoId,
    String productoNombre,
    String talla,
    Integer cantidad
) {}