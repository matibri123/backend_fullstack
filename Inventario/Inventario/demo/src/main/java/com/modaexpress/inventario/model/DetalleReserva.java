package com.modaexpress.inventario.model;

import jakarta.persistence.*;

@Entity
@Table(name = "detalles_reserva")
public class DetalleReserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reserva_id", nullable = false)
    private ReservaStock reserva;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "inventario_id", nullable = false)
    private Inventario inventario;

    @Column(nullable = false)
    private Integer cantidad;

    public DetalleReserva() {}

    public DetalleReserva(ReservaStock reserva, Inventario inventario, Integer cantidad) {
        this.reserva = reserva;
        this.inventario = inventario;
        this.cantidad = cantidad;
    }

    public Long getId() { return id; }
    public ReservaStock getReserva() { return reserva; }
    public Inventario getInventario() { return inventario; }
    public Integer getCantidad() { return cantidad; }
}