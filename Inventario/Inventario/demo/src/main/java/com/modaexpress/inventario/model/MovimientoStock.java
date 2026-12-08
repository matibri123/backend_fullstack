package com.modaexpress.inventario.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "movimientos_stock")
public class MovimientoStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "inventario_id", nullable = false)
    private Inventario inventario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private TipoMovimiento tipo;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "stock_anterior", nullable = false)
    private Integer stockAnterior;

    @Column(name = "stock_nuevo", nullable = false)
    private Integer stockNuevo;

    @Column(length = 255)
    private String motivo;

    @Column(name = "usuario_correo", length = 120)
    private String usuarioCorreo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    public MovimientoStock() {}

    public MovimientoStock(Inventario inventario, TipoMovimiento tipo, Integer cantidad,
                           Integer stockAnterior, Integer stockNuevo, String motivo, String usuarioCorreo) {
        this.inventario = inventario;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.stockAnterior = stockAnterior;
        this.stockNuevo = stockNuevo;
        this.motivo = motivo;
        this.usuarioCorreo = usuarioCorreo;
        this.fecha = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Inventario getInventario() { return inventario; }
    public TipoMovimiento getTipo() { return tipo; }
    public Integer getCantidad() { return cantidad; }
    public Integer getStockAnterior() { return stockAnterior; }
    public Integer getStockNuevo() { return stockNuevo; }
    public String getMotivo() { return motivo; }
    public String getUsuarioCorreo() { return usuarioCorreo; }
    public LocalDateTime getFecha() { return fecha; }
}