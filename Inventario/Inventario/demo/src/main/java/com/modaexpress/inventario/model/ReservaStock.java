package com.modaexpress.inventario.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reservas_stock")
public class ReservaStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "referencia_orden", nullable = false, length = 60)
    private String referenciaOrden;

    @Column(name = "usuario_correo", nullable = false, length = 120)
    private String usuarioCorreo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado = EstadoReserva.ACTIVA;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_expiracion", nullable = false)
    private LocalDateTime fechaExpiracion;

    @OneToMany(mappedBy = "reserva", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DetalleReserva> detalles = new ArrayList<>();

    public ReservaStock() {}

    public ReservaStock(String referenciaOrden, String usuarioCorreo, int minutosExpiracion) {
        this.referenciaOrden = referenciaOrden;
        this.usuarioCorreo = usuarioCorreo;
        this.estado = EstadoReserva.ACTIVA;
        this.fechaCreacion = LocalDateTime.now();
        this.fechaExpiracion = this.fechaCreacion.plusMinutes(minutosExpiracion);
    }

    public void agregarDetalle(Inventario inventario, Integer cantidad) {
        DetalleReserva detalle = new DetalleReserva(this, inventario, cantidad);
        this.detalles.add(detalle);
    }

    public Long getId() { return id; }
    public String getReferenciaOrden() { return referenciaOrden; }
    public void setReferenciaOrden(String referenciaOrden) { this.referenciaOrden = referenciaOrden; }
    public String getUsuarioCorreo() { return usuarioCorreo; }
    public void setUsuarioCorreo(String usuarioCorreo) { this.usuarioCorreo = usuarioCorreo; }
    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getFechaExpiracion() { return fechaExpiracion; }
    public List<DetalleReserva> getDetalles() { return detalles; }
}