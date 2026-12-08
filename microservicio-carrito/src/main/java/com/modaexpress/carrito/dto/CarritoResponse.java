package com.modaexpress.carrito.dto;
import com.modaexpress.carrito.model.Carrito;
import java.util.List;
public record CarritoResponse(Long id, String usuarioCorreo, List<ItemCarritoResponse> items, Integer subtotal, Integer envio, Integer total) {
    public static CarritoResponse fromEntity(Carrito c) {
        List<ItemCarritoResponse> lista = c.getItems().stream().map(ItemCarritoResponse::fromEntity).toList();
        int sub = lista.stream().mapToInt(ItemCarritoResponse::subtotal).sum();
        int env = lista.isEmpty() ? 0 : 3500;
        return new CarritoResponse(c.getId(), c.getUsuarioCorreo(), lista, sub, env, sub + env);
    }
}
