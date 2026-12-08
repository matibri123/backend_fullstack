package com.modaexpress.carrito.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name = "carritos")
public class Carrito {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "usuario_correo", nullable = false, unique = true) private String usuarioCorreo;
    @Column(name = "fecha_creacion", nullable = false) private LocalDateTime fechaCreacion = LocalDateTime.now();
    @Column(name = "fecha_actualizacion", nullable = false) private LocalDateTime fechaActualizacion = LocalDateTime.now();
    @OneToMany(mappedBy = "carrito", cascade = CascadeType.ALL, orphanRemoval = true) private List<ItemCarrito> items = new ArrayList<>();
    public Carrito() {}
    public Carrito(String usuarioCorreo) { this.usuarioCorreo = usuarioCorreo; }
    public void agregarItem(ItemCarrito item) { items.add(item); item.setCarrito(this); this.fechaActualizacion = LocalDateTime.now(); }
    public Long getId() { return id; }
    public String getUsuarioCorreo() { return usuarioCorreo; }
    public void setUsuarioCorreo(String u) { this.usuarioCorreo = u; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(LocalDateTime f) { this.fechaActualizacion = f; }
    public List<ItemCarrito> getItems() { return items; }
}
