package com.modaexpress.devoluciones.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "detalles_devolucion",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_devolucion_detalle_pedido",
            columnNames = {
                "devolucion_id",
                "detalle_pedido_id"
            }
        )
    },
    indexes = {
        @Index(
            name = "idx_detalle_devolucion",
            columnList = "devolucion_id"
        ),
        @Index(
            name = "idx_detalle_producto",
            columnList = "producto_id"
        ),
        @Index(
            name = "idx_detalle_pedido",
            columnList = "detalle_pedido_id"
        )
    }
)
public class DetalleDevolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "devolucion_id",
        nullable = false,
        updatable = false
    )
    private Devolucion devolucion;

    @Column(
        name = "detalle_pedido_id",
        nullable = false,
        updatable = false
    )
    private Long detallePedidoId;

    @Column(
        name = "producto_id",
        nullable = false,
        updatable = false,
        length = 50
    )
    private String productoId;

    @Column(
        name = "nombre_producto",
        length = 200
    )
    private String nombreProducto;

    @Column(
        name = "talla_original",
        length = 30
    )
    private String tallaOriginal;

    @Column(
        name = "talla_solicitada",
        length = 30,
        updatable = false
    )
    private String tallaSolicitada;

    @Column(
        name = "cantidad",
        nullable = false,
        updatable = false
    )
    private Integer cantidad;

    @Column(
        name = "precio_unitario_validado",
        precision = 19,
        scale = 2
    )
    private BigDecimal precioUnitarioValidado;

    @Column(
        name = "monto_validado",
        precision = 19,
        scale = 2
    )
    private BigDecimal montoValidado;

    @Column(
        name = "detalle_validado",
        nullable = false
    )
    private boolean detalleValidado = false;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado_producto",
        nullable = false,
        length = 40
    )
    private EstadoProductoDevuelto estadoProducto =
        EstadoProductoDevuelto.PENDIENTE_RECEPCION;

    @Column(
        name = "observaciones_inspeccion",
        length = 1000
    )
    private String observacionesInspeccion;

    @Column(
        name = "inspeccionado_por",
        length = 254
    )
    private String inspeccionadoPor;

    @Column(name = "fecha_inspeccion")
    private Instant fechaInspeccion;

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

    public DetalleDevolucion() {
    }

    @PrePersist
    public void antesDeCrear() {

        Instant ahora = Instant.now();

        fechaCreacion = ahora;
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

    public Devolucion getDevolucion() {
        return devolucion;
    }

    public void setDevolucion(Devolucion devolucion) {
        this.devolucion = devolucion;
    }

    public Long getDetallePedidoId() {
        return detallePedidoId;
    }

    public void setDetallePedidoId(Long detallePedidoId) {
        this.detallePedidoId = detallePedidoId;
    }

    public String getProductoId() {
        return productoId;
    }

    public void setProductoId(String productoId) {
        this.productoId = productoId;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public void setNombreProducto(String nombreProducto) {
        this.nombreProducto = nombreProducto;
    }

    public String getTallaOriginal() {
        return tallaOriginal;
    }

    public void setTallaOriginal(String tallaOriginal) {
        this.tallaOriginal = tallaOriginal;
    }

    public String getTallaSolicitada() {
        return tallaSolicitada;
    }

    public void setTallaSolicitada(String tallaSolicitada) {
        this.tallaSolicitada = tallaSolicitada;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getPrecioUnitarioValidado() {
        return precioUnitarioValidado;
    }

    public void setPrecioUnitarioValidado(
            BigDecimal precioUnitarioValidado) {

        this.precioUnitarioValidado =
            precioUnitarioValidado;
    }

    public BigDecimal getMontoValidado() {
        return montoValidado;
    }

    public void setMontoValidado(
            BigDecimal montoValidado) {

        this.montoValidado = montoValidado;
    }

    public boolean isDetalleValidado() {
        return detalleValidado;
    }

    public void setDetalleValidado(
            boolean detalleValidado) {

        this.detalleValidado = detalleValidado;
    }

    public EstadoProductoDevuelto getEstadoProducto() {
        return estadoProducto;
    }

    public void setEstadoProducto(
            EstadoProductoDevuelto estadoProducto) {

        this.estadoProducto = estadoProducto;
    }

    public String getObservacionesInspeccion() {
        return observacionesInspeccion;
    }

    public void setObservacionesInspeccion(
            String observacionesInspeccion) {

        this.observacionesInspeccion =
            observacionesInspeccion;
    }

    public String getInspeccionadoPor() {
        return inspeccionadoPor;
    }

    public void setInspeccionadoPor(
            String inspeccionadoPor) {

        this.inspeccionadoPor = inspeccionadoPor;
    }

    public Instant getFechaInspeccion() {
        return fechaInspeccion;
    }

    public void setFechaInspeccion(
            Instant fechaInspeccion) {

        this.fechaInspeccion = fechaInspeccion;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }
}