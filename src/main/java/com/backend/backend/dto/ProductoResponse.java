package com.backend.backend.dto;

import com.backend.backend.model.Producto;

public record ProductoResponse(

    String id,
    String nombre,
    Long categoriaId,
    String categoriaNombre,
    String imagen,
    Integer precio,
    Integer stock,
    String descripcion

) {
    public static ProductoResponse fromEntity(Producto producto) {
        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getCategoria().getId(),
                producto.getCategoria().getNombre(),
                producto.getImagen(),
                producto.getPrecio(),
                producto.getStock(),
                producto.getDescripcion()
        );
    }
}