package com.modaexpress.carrito.service;
import com.modaexpress.carrito.dto.*;
import com.modaexpress.carrito.model.*;
import com.modaexpress.carrito.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.*;
@Service
public class CarritoService {
    private final CarritoRepository carritoRepo;
    private final ItemCarritoRepository itemRepo;
    private final RestClient restClient;
    public CarritoService(CarritoRepository c, ItemCarritoRepository i, @Value("${backend.catalogo.url}") String url) {
        this.carritoRepo = c; this.itemRepo = i; this.restClient = RestClient.builder().baseUrl(url).build();
    }
    @Transactional public CarritoResponse obtenerCarrito(String correo) { return CarritoResponse.fromEntity(obtenerOCrear(correo)); }
    @Transactional public CarritoResponse agregarItem(String correo, ItemCarritoRequest req) {
        Carrito c = obtenerOCrear(correo);
        String pid = req.productoId().trim().toUpperCase(Locale.ROOT);
        String talla = req.talla().trim().toUpperCase(Locale.ROOT);
        String color = (req.color() == null || req.color().isBlank()) ? "ESTANDAR" : req.color().trim().toUpperCase(Locale.ROOT);
        Map<String, Object> prod = consultarProducto(pid);
        int stock = ((Number) prod.get("stock")).intValue();
        int precio = ((Number) prod.get("precio")).intValue();
        Optional<ItemCarrito> ex = c.getItems().stream().filter(i -> i.getProductoId().equals(pid) && i.getTalla().equals(talla) && i.getColor().equals(color)).findFirst();
        int actual = ex.map(ItemCarrito::getCantidad).orElse(0);
        if (actual + req.cantidad() > stock) throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente");
        if (ex.isPresent()) { ex.get().setCantidad(actual + req.cantidad()); ex.get().setPrecio(precio); }
        else {
            ItemCarrito n = new ItemCarrito(); n.setProductoId(pid); n.setNombre((String) prod.get("nombre")); n.setImagen((String) prod.get("imagen"));
            n.setPrecio(precio); n.setTalla(talla); n.setColor(color); n.setCantidad(req.cantidad()); c.agregarItem(n);
        }
        c.setFechaActualizacion(LocalDateTime.now());
        return CarritoResponse.fromEntity(carritoRepo.save(c));
    }
    @Transactional public CarritoResponse actualizarItem(String correo, Long itemId, ActualizarItemRequest req) {
        Carrito c = obtenerOCrear(correo);
        ItemCarrito item = itemRepo.findById(itemId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!item.getCarrito().getId().equals(c.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        Map<String, Object> prod = consultarProducto(item.getProductoId());
        if (req.cantidad() > ((Number) prod.get("stock")).intValue()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente");
        item.setTalla(req.talla().trim().toUpperCase(Locale.ROOT)); item.setCantidad(req.cantidad()); item.setPrecio(((Number) prod.get("precio")).intValue());
        c.setFechaActualizacion(LocalDateTime.now());
        return CarritoResponse.fromEntity(carritoRepo.save(c));
    }
    @Transactional public CarritoResponse eliminarItem(String correo, Long itemId) {
        Carrito c = obtenerOCrear(correo);
        ItemCarrito item = itemRepo.findById(itemId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!item.getCarrito().getId().equals(c.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        c.getItems().remove(item); c.setFechaActualizacion(LocalDateTime.now());
        return CarritoResponse.fromEntity(carritoRepo.save(c));
    }
    @Transactional public void vaciarCarrito(String correo) {
        Carrito c = obtenerOCrear(correo); c.getItems().clear(); c.setFechaActualizacion(LocalDateTime.now()); carritoRepo.save(c);
    }
    private Carrito obtenerOCrear(String correo) { return carritoRepo.findByUsuarioCorreo(correo).orElseGet(() -> carritoRepo.save(new Carrito(correo))); }
    @SuppressWarnings("unchecked") private Map<String, Object> consultarProducto(String pid) {
        try { return restClient.get().uri("/{id}", pid).retrieve().body(Map.class); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"); }
    }
}
