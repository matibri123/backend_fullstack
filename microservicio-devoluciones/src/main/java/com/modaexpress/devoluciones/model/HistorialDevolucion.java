package com.modaexpress.devoluciones.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "historial_devoluciones",
    indexes = {
        @Index(
            name = "idx_historial_devolucion",
            columnList = "devolucion_id"
        ),
        @Index(
            name = "idx_historial_fecha",
            columnList = "fecha"
        ),
        @Index(
            name = "idx_historial_responsable",
            columnList = "responsable"
        )
    }
)
public class HistorialDevolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "devolucion_id",
        nullable = false,
        updatable = false
    )
    private Devolucion devolucion;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado_anterior",
        length = 40,
        updatable = false
    )
    private EstadoDevolucion estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado_nuevo",
        nullable = false,
        length = 40,
        updatable = false
    )
    private EstadoDevolucion estadoNuevo;

    @Column(
        name = "accion",
        nullable = false,
        length = 100,
        updatable = false
    )
    private String accion;

    @Column(
        name = "responsable",
        nullable = false,
        length = 254,
        updatable = false
    )
    private String responsable;

    @Column(
        name = "rol_responsable",
        nullable = false,
        length = 50,
        updatable = false
    )
    private String rolResponsable;

    @Column(
        name = "observaciones",
        length = 1000,
        updatable = false
    )
    private String observaciones;

    @Column(
        name = "correlation_id",
        nullable = false,
        length = 64,
        updatable = false
    )
    private String correlationId;

    @Column(
        name = "fecha",
        nullable = false,
        updatable = false
    )
    private Instant fecha;

    public HistorialDevolucion() {
    }

    @PrePersist
    public void antesDeCrear() {

        fecha = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Devolucion getDevolucion() {
        return devolucion;
    }

    public void setDevolucion(
            Devolucion devolucion) {

        this.devolucion = devolucion;
    }

    public EstadoDevolucion getEstadoAnterior() {
        return estadoAnterior;
    }

    public void setEstadoAnterior(
            EstadoDevolucion estadoAnterior) {

        this.estadoAnterior = estadoAnterior;
    }

    public EstadoDevolucion getEstadoNuevo() {
        return estadoNuevo;
    }

    public void setEstadoNuevo(
            EstadoDevolucion estadoNuevo) {

        this.estadoNuevo = estadoNuevo;
    }

    public String getAccion() {
        return accion;
    }

    public void setAccion(String accion) {
        this.accion = accion;
    }

    public String getResponsable() {
        return responsable;
    }

    public void setResponsable(
            String responsable) {

        this.responsable = responsable;
    }

    public String getRolResponsable() {
        return rolResponsable;
    }

    public void setRolResponsable(
            String rolResponsable) {

        this.rolResponsable = rolResponsable;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(
            String observaciones) {

        this.observaciones = observaciones;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(
            String correlationId) {

        this.correlationId = correlationId;
    }

    public Instant getFecha() {
        return fecha;
    }
}