package com.modaexpress.devoluciones.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "devoluciones",
    indexes = {
        @Index(
            name = "idx_devolucion_pedido",
            columnList = "pedido_id"
        ),
        @Index(
            name = "idx_devolucion_usuario",
            columnList = "usuario_email"
        ),
        @Index(
            name = "idx_devolucion_estado",
            columnList = "estado"
        ),
        @Index(
            name = "idx_devolucion_fecha",
            columnList = "fecha_solicitud"
        )
    }
)
public class Devolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(
        name = "pedido_id",
        nullable = false,
        updatable = false
    )
    private Long pedidoId;

    @Column(
        name = "usuario_email",
        nullable = false,
        length = 254,
        updatable = false
    )
    private String usuarioEmail;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "tipo_devolucion",
        nullable = false,
        length = 40,
        updatable = false
    )
    private TipoDevolucion tipoDevolucion;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "motivo",
        nullable = false,
        length = 50,
        updatable = false
    )
    private MotivoDevolucion motivo;

    @Column(
        name = "descripcion",
        length = 1000,
        updatable = false
    )
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado",
        nullable = false,
        length = 40
    )
    private EstadoDevolucion estado =
        EstadoDevolucion.SOLICITADA;

    @Column(
        name = "monto_total",
        precision = 19,
        scale = 2,
        nullable = false
    )
    private BigDecimal montoTotal = BigDecimal.ZERO;

    @Column(
        name = "compra_validada",
        nullable = false
    )
    private boolean compraValidada = false;

    @Column(
        name = "fecha_solicitud",
        nullable = false,
        updatable = false
    )
    private Instant fechaSolicitud;

    @Column(
        name = "fecha_actualizacion",
        nullable = false
    )
    private Instant fechaActualizacion;

    @Column(name = "fecha_resolucion")
    private Instant fechaResolucion;

    @Column(
        name = "revisado_por",
        length = 254
    )
    private String revisadoPor;

    @Column(
        name = "observaciones_administrativas",
        length = 1000
    )
    private String observacionesAdministrativas;

    @Column(
        name = "correlation_id",
        nullable = false,
        unique = true,
        length = 64,
        updatable = false
    )
    private String correlationId;

    public Devolucion() {
    }

    @PrePersist
    public void antesDeCrear() {

        Instant ahora = Instant.now();

        fechaSolicitud = ahora;
        fechaActualizacion = ahora;
    }

    @PreUpdate
    public void antesDeActualizar() {

        fechaActualizacion = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public void setPedidoId(Long pedidoId) {
        this.pedidoId = pedidoId;
    }

    public String getUsuarioEmail() {
        return usuarioEmail;
    }

    public void setUsuarioEmail(String usuarioEmail) {
        this.usuarioEmail = usuarioEmail;
    }

    public TipoDevolucion getTipoDevolucion() {
        return tipoDevolucion;
    }

    public void setTipoDevolucion(
            TipoDevolucion tipoDevolucion) {

        this.tipoDevolucion = tipoDevolucion;
    }

    public MotivoDevolucion getMotivo() {
        return motivo;
    }

    public void setMotivo(MotivoDevolucion motivo) {
        this.motivo = motivo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public EstadoDevolucion getEstado() {
        return estado;
    }

    public void setEstado(EstadoDevolucion estado) {
        this.estado = estado;
    }

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(BigDecimal montoTotal) {
        this.montoTotal = montoTotal;
    }

    public boolean isCompraValidada() {
        return compraValidada;
    }

    public void setCompraValidada(boolean compraValidada) {
        this.compraValidada = compraValidada;
    }

    public Instant getFechaSolicitud() {
        return fechaSolicitud;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }

    public Instant getFechaResolucion() {
        return fechaResolucion;
    }

    public void setFechaResolucion(
            Instant fechaResolucion) {

        this.fechaResolucion = fechaResolucion;
    }

    public String getRevisadoPor() {
        return revisadoPor;
    }

    public void setRevisadoPor(String revisadoPor) {
        this.revisadoPor = revisadoPor;
    }

    public String getObservacionesAdministrativas() {
        return observacionesAdministrativas;
    }

    public void setObservacionesAdministrativas(
            String observacionesAdministrativas) {

        this.observacionesAdministrativas =
            observacionesAdministrativas;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }
}