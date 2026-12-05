package com.modaexpress.auditoria.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "alertas_seguridad",
    indexes = {
        @Index(
            name = "idx_alerta_estado",
            columnList = "estado"
        ),
        @Index(
            name = "idx_alerta_fecha",
            columnList = "fecha_creacion"
        ),
        @Index(
            name = "idx_alerta_ip",
            columnList = "direccion_ip"
        )
    }
)
public class AlertaSeguridad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "evento_id",
        nullable = false,
        updatable = false
    )
    private EventoAuditoria eventoOrigen;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "tipo_evento",
        nullable = false,
        updatable = false
    )
    private TipoEvento tipoEvento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private NivelSeveridad severidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoAlerta estado = EstadoAlerta.PENDIENTE;

    @Column(
        nullable = false,
        length = 150,
        updatable = false
    )
    private String titulo;

    @Column(
        nullable = false,
        length = 500,
        updatable = false
    )
    private String descripcion;

    @Column(
        name = "direccion_ip",
        length = 45,
        updatable = false
    )
    private String direccionIp;

    @Column(name = "usuario_id", updatable = false)
    private Long usuarioId;

    @Column(
        name = "intentos_detectados",
        nullable = false,
        updatable = false
    )
    private Integer intentosDetectados = 0;

    @Column(
        name = "fecha_creacion",
        nullable = false,
        updatable = false
    )
    private Instant fechaCreacion;

    @Column(name = "fecha_revision")
    private Instant fechaRevision;

    @Column(name = "revisado_por", length = 150)
    private String revisadoPor;

    @Column(length = 500)
    private String observaciones;

    public AlertaSeguridad() {
    }

    @PrePersist
    public void asignarFecha() {
        this.fechaCreacion = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public EventoAuditoria getEventoOrigen() {
        return eventoOrigen;
    }

    public void setEventoOrigen(EventoAuditoria eventoOrigen) {
        this.eventoOrigen = eventoOrigen;
    }

    public TipoEvento getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(TipoEvento tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public NivelSeveridad getSeveridad() {
        return severidad;
    }

    public void setSeveridad(NivelSeveridad severidad) {
        this.severidad = severidad;
    }

    public EstadoAlerta getEstado() {
        return estado;
    }

    public void setEstado(EstadoAlerta estado) {
        this.estado = estado;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDireccionIp() {
        return direccionIp;
    }

    public void setDireccionIp(String direccionIp) {
        this.direccionIp = direccionIp;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Integer getIntentosDetectados() {
        return intentosDetectados;
    }

    public void setIntentosDetectados(Integer intentosDetectados) {
        this.intentosDetectados = intentosDetectados;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaRevision() {
        return fechaRevision;
    }

    public void setFechaRevision(Instant fechaRevision) {
        this.fechaRevision = fechaRevision;
    }

    public String getRevisadoPor() {
        return revisadoPor;
    }

    public void setRevisadoPor(String revisadoPor) {
        this.revisadoPor = revisadoPor;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}