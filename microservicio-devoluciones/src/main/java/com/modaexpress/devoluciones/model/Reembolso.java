package com.modaexpress.devoluciones.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "reembolsos",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_reembolso_devolucion",
            columnNames = "devolucion_id"
        ),
        @UniqueConstraint(
            name = "uk_reembolso_idempotencia",
            columnNames = "clave_idempotencia"
        )
    },
    indexes = {
        @Index(
            name = "idx_reembolso_estado",
            columnList = "estado"
        ),
        @Index(
            name = "idx_reembolso_pago",
            columnList = "pago_id"
        ),
        @Index(
            name = "idx_reembolso_fecha",
            columnList = "fecha_creacion"
        )
    }
)
public class Reembolso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "devolucion_id",
        nullable = false,
        updatable = false
    )
    private Devolucion devolucion;

    @Column(
        name = "pago_id",
        nullable = false,
        updatable = false
    )
    private Long pagoId;

    @Column(
        name = "monto",
        precision = 19,
        scale = 2,
        nullable = false,
        updatable = false
    )
    private BigDecimal monto;

    @Column(
        name = "moneda",
        nullable = false,
        length = 3,
        updatable = false
    )
    private String moneda = "CLP";

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado",
        nullable = false,
        length = 40
    )
    private EstadoReembolso estado =
        EstadoReembolso.PENDIENTE;

    @Column(
        name = "clave_idempotencia",
        nullable = false,
        length = 64,
        updatable = false
    )
    private String claveIdempotencia;

    @Column(
        name = "referencia_externa",
        length = 150
    )
    private String referenciaExterna;

    @Column(
        name = "intentos",
        nullable = false
    )
    private Integer intentos = 0;

    @Column(
        name = "codigo_error",
        length = 80
    )
    private String codigoError;

    @Column(
        name = "mensaje_error",
        length = 500
    )
    private String mensajeError;

    @Column(
        name = "autorizado_por",
        nullable = false,
        length = 254,
        updatable = false
    )
    private String autorizadoPor;

    @Column(
        name = "fecha_creacion",
        nullable = false,
        updatable = false
    )
    private Instant fechaCreacion;

    @Column(
        name = "fecha_actualizacion",
        nullable = false
    )
    private Instant fechaActualizacion;

    @Column(name = "fecha_ultimo_intento")
    private Instant fechaUltimoIntento;

    @Column(name = "fecha_completado")
    private Instant fechaCompletado;

    public Reembolso() {
    }

    @PrePersist
    public void antesDeCrear() {

        Instant ahora = Instant.now();

        fechaCreacion = ahora;
        fechaActualizacion = ahora;

        if (claveIdempotencia == null
                || claveIdempotencia.isBlank()) {

            claveIdempotencia =
                UUID.randomUUID().toString();
        }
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

    public Devolucion getDevolucion() {
        return devolucion;
    }

    public void setDevolucion(
            Devolucion devolucion) {

        this.devolucion = devolucion;
    }

    public Long getPagoId() {
        return pagoId;
    }

    public void setPagoId(Long pagoId) {
        this.pagoId = pagoId;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public EstadoReembolso getEstado() {
        return estado;
    }

    public void setEstado(
            EstadoReembolso estado) {

        this.estado = estado;
    }

    public String getClaveIdempotencia() {
        return claveIdempotencia;
    }

    public String getReferenciaExterna() {
        return referenciaExterna;
    }

    public void setReferenciaExterna(
            String referenciaExterna) {

        this.referenciaExterna =
            referenciaExterna;
    }

    public Integer getIntentos() {
        return intentos;
    }

    public void setIntentos(Integer intentos) {
        this.intentos = intentos;
    }

    public String getCodigoError() {
        return codigoError;
    }

    public void setCodigoError(
            String codigoError) {

        this.codigoError = codigoError;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(
            String mensajeError) {

        this.mensajeError = mensajeError;
    }

    public String getAutorizadoPor() {
        return autorizadoPor;
    }

    public void setAutorizadoPor(
            String autorizadoPor) {

        this.autorizadoPor = autorizadoPor;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }

    public Instant getFechaUltimoIntento() {
        return fechaUltimoIntento;
    }

    public void setFechaUltimoIntento(
            Instant fechaUltimoIntento) {

        this.fechaUltimoIntento =
            fechaUltimoIntento;
    }

    public Instant getFechaCompletado() {
        return fechaCompletado;
    }

    public void setFechaCompletado(
            Instant fechaCompletado) {

        this.fechaCompletado = fechaCompletado;
    }
}
