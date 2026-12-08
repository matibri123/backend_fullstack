package com.modaexpress.carrito.dto;
import com.modaexpress.carrito.model.ItemCarrito;
public record ItemCarritoResponse(Long id, String productoId, String nombre, String imagen, Integer precio, String talla, String color, Integer cantidad, Integer subtotal) {
    public static ItemCarritoResponse fromEntity(ItemCarrito i) {
        return new ItemCarritoResponse(i.getId(), i.getProductoId(), i.getNombre(), i.getImagen(), i.getPrecio(), i.getTalla(), i.getColor(), i.getCantidad(), i.getPrecio() * i.getCantidad());
    }
}
