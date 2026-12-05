package com.modaexpress.carrito.model;
import jakarta.persistence.*;
@Entity @Table(name = "items_carrito")
public class ItemCarrito {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "carrito_id", nullable = false) private Carrito carrito;
    @Column(name = "producto_id", nullable = false, length = 20) private String productoId;
    @Column(nullable = false) private String nombre;
    @Column(nullable = false) private String imagen;
    @Column(nullable = false) private Integer precio;
    @Column(nullable = false, length = 10) private String talla;
    @Column(nullable = false, length = 30) private String color = "ESTANDAR";
    @Column(nullable = false) private Integer cantidad;
    public ItemCarrito() {}
    public Long getId() { return id; }
    public Carrito getCarrito() { return carrito; }
    public void setCarrito(Carrito c) { this.carrito = c; }
    public String getProductoId() { return productoId; }
    public void setProductoId(String p) { this.productoId = p; }
    public String getNombre() { return nombre; }
    public void setNombre(String n) { this.nombre = n; }
    public String getImagen() { return imagen; }
    public void setImagen(String i) { this.imagen = i; }
    public Integer getPrecio() { return precio; }
    public void setPrecio(Integer p) { this.precio = p; }
    public String getTalla() { return talla; }
    public void setTalla(String t) { this.talla = t; }
    public String getColor() { return color; }
    public void setColor(String c) { this.color = c; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer c) { this.cantidad = c; }
}
