package com.backend.backend.dto;

import com.backend.backend.model.Categoria;

public record CategoriaResponse(

    Long id,
    String nombre

) {
    public static CategoriaResponse fromEntity(Categoria categoria) {
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNombre()
        );
    }
}