package com.backend.backend.dto;

import com.backend.backend.model.DetalleBoleta;

public record DetalleBoletaResponse(

    Long id,
    String productoId,
    String productoNombre,
    String productoImagen,
    String talla,
    Integer cantidad,
    Integer precioUnitario,
    Integer subtotal

) {
    public static DetalleBoletaResponse fromEntity(DetalleBoleta detalle) {
        return new DetalleBoletaResponse(
                detalle.getId(),
                detalle.getProducto().getId(),
                detalle.getProducto().getNombre(),
                detalle.getProducto().getImagen(),
                detalle.getTalla(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getSubtotal()
        );
    }
}