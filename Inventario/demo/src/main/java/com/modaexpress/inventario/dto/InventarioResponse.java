// InventarioResponse.java
package com.modaexpress.inventario.dto;

import com.modaexpress.inventario.model.Inventario;

public record InventarioResponse(
        Long id,
        String productoId,
        String talla,
        String color,
        Integer stockDisponible,
        Integer stockReservado,
        Integer stockMinimo,
        boolean alertaStockBajo
) {
    public static InventarioResponse fromEntity(Inventario inv) {
        return new InventarioResponse(
                inv.getId(),
                inv.getProductoId(),
                inv.getTalla(),
                inv.getColor(),
                inv.getStockDisponible(),
                inv.getStockReservado(),
                inv.getStockMinimo(),
                inv.getStockDisponible() <= inv.getStockMinimo()
        );
    }
}