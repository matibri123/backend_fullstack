package com.modaexpress.auditoria.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "eventos_auditoria",
    indexes = {
        @Index(
            name = "idx_tipo_fecha",
            columnList = "tipo_evento, fecha"
        ),
        @Index(
            name = "idx_usuario",
            columnList = "usuario_id"
        ),
        @Index(
            name = "idx_ip_fecha",
            columnList = "direccion_ip, fecha"
        ),
        @Index(
            name = "idx_correlation",
            columnList = "correlation_id"
        ),
        @Index(
            name = "idx_severidad",
            columnList = "severidad"
        )
    }
)
public class EventoAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", updatable = false)
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "tipo_evento",
        nullable = false,
        updatable = false
    )
    private TipoEvento tipoEvento;

    @Column(
        nullable = false,
        length = 80,
        updatable = false
    )
    private String microservicio;

    @Column(
        nullable = false,
        length = 120,
        updatable = false
    )
    private String accion;

    @Column(length = 150, updatable = false)
    private String recurso;

    @Column(
        nullable = false,
        length = 50,
        updatable = false
    )
    private String resultado;

    @Column(
        name = "direccion_ip",
        length = 45,
        updatable = false
    )
    private String direccionIp;

    @Column(
        name = "correlation_id",
        nullable = false,
        length = 64,
        updatable = false
    )
    private String correlationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private NivelSeveridad severidad;

    @Column(nullable = false, updatable = false)
    private Instant fecha;

    public EventoAuditoria() {
    }

    @PrePersist
    public void asignarFecha() {
        this.fecha = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public TipoEvento getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(TipoEvento tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public String getMicroservicio() {
        return microservicio;
    }

    public void setMicroservicio(String microservicio) {
        this.microservicio = microservicio;
    }

    public String getAccion() {
        return accion;
    }

    public void setAccion(String accion) {
        this.accion = accion;
    }

    public String getRecurso() {
        return recurso;
    }

    public void setRecurso(String recurso) {
        this.recurso = recurso;
    }

    public String getResultado() {
        return resultado;
    }

    public void setResultado(String resultado) {
        this.resultado = resultado;
    }

    public String getDireccionIp() {
        return direccionIp;
    }

    public void setDireccionIp(String direccionIp) {
        this.direccionIp = direccionIp;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public NivelSeveridad getSeveridad() {
        return severidad;
    }

    public void setSeveridad(NivelSeveridad severidad) {
        this.severidad = severidad;
    }

    public Instant getFecha() {
        return fecha;
    }
}