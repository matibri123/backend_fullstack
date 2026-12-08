package com.modaexpress.pagos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

@Entity
@Table(name = "pagos")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "codigo_transaccion", nullable = false, unique = true, length = 40)
    private String codigoTransaccion;

    @Column(name = "boleta_id")
    private Long boletaId;

    @Column(name = "referencia_orden", length = 60)
    private String referenciaOrden;

    @NotBlank
    @Column(name = "usuario_correo", nullable = false, length = 120)
    private String usuarioCorreo;

    @NotNull
    @Positive
    @Column(nullable = false)
    private Integer monto;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 25)
    private MetodoPago metodoPago;

    @Column(name = "ultimos_digitos", length = 4)
    private String ultimosDigitos;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPago estado;

    @Column(name = "mensaje_gateway", length = 255)
    private String mensajeGateway;

    @Column(name = "motivo_reembolso", length = 255)
    private String motivoReembolso;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    @Version
    private Long version;

    public Pago() {}

    @PrePersist
    public void prePersist() {
        this.fechaCreacion = LocalDateTime.now();
        this.fechaActualizacion = this.fechaCreacion;
    }

    @PreUpdate
    public void preUpdate() {
        this.fechaActualizacion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getCodigoTransaccion() { return codigoTransaccion; }
    public void setCodigoTransaccion(String codigoTransaccion) { this.codigoTransaccion = codigoTransaccion; }
    public Long getBoletaId() { return boletaId; }
    public void setBoletaId(Long boletaId) { this.boletaId = boletaId; }
    public String getReferenciaOrden() { return referenciaOrden; }
    public void setReferenciaOrden(String referenciaOrden) { this.referenciaOrden = referenciaOrden; }
    public String getUsuarioCorreo() { return usuarioCorreo; }
    public void setUsuarioCorreo(String usuarioCorreo) { this.usuarioCorreo = usuarioCorreo; }
    public Integer getMonto() { return monto; }
    public void setMonto(Integer monto) { this.monto = monto; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public void setMetodoPago(MetodoPago metodoPago) { this.metodoPago = metodoPago; }
    public String getUltimosDigitos() { return ultimosDigitos; }
    public void setUltimosDigitos(String ultimosDigitos) { this.ultimosDigitos = ultimosDigitos; }
    public EstadoPago getEstado() { return estado; }
    public void setEstado(EstadoPago estado) { this.estado = estado; }
    public String getMensajeGateway() { return mensajeGateway; }
    public void setMensajeGateway(String mensajeGateway) { this.mensajeGateway = mensajeGateway; }
    public String getMotivoReembolso() { return motivoReembolso; }
    public void setMotivoReembolso(String motivoReembolso) { this.motivoReembolso = motivoReembolso; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public Long getVersion() { return version; }
}