package com.modaexpress.inventario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Entity
@Table(
    name = "inventario",
    uniqueConstraints = @UniqueConstraint(columnNames = {"producto_id", "talla", "color"})
)
public class Inventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "producto_id", nullable = false, length = 20)
    private String productoId;

    @NotBlank
    @Column(nullable = false, length = 10)
    private String talla;

    @NotBlank
    @Column(nullable = false, length = 30)
    private String color = "UNICO";

    @NotNull
    @PositiveOrZero
    @Column(name = "stock_disponible", nullable = false)
    private Integer stockDisponible = 0;

    @NotNull
    @PositiveOrZero
    @Column(name = "stock_reservado", nullable = false)
    private Integer stockReservado = 0;

    @NotNull
    @PositiveOrZero
    @Column(name = "stock_minimo", nullable = false)
    private Integer stockMinimo = 5;

    @Version
    private Long version;

    public Inventario() {}

    public Inventario(String productoId, String talla, String color, Integer stockDisponible, Integer stockMinimo) {
        this.productoId = productoId;
        this.talla = talla;
        this.color = color;
        this.stockDisponible = stockDisponible;
        this.stockReservado = 0;
        this.stockMinimo = stockMinimo != null ? stockMinimo : 5;
    }

    // Getters y Setters
    public Long getId() { return id; }
    public String getProductoId() { return productoId; }
    public void setProductoId(String productoId) { this.productoId = productoId; }
    public String getTalla() { return talla; }
    public void setTalla(String talla) { this.talla = talla; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public Integer getStockDisponible() { return stockDisponible; }
    public void setStockDisponible(Integer stockDisponible) { this.stockDisponible = stockDisponible; }
    public Integer getStockReservado() { return stockReservado; }
    public void setStockReservado(Integer stockReservado) { this.stockReservado = stockReservado; }
    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }
    public Long getVersion() { return version; }
}