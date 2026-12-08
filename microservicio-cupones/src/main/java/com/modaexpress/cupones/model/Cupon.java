package com.modaexpress.cupones.model;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cupones")
public class Cupon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Column(nullable = false, unique = true, length = 30)
    private String codigo;
    @Column(length = 150)
    private String descripcion;
    @NotNull @Enumerated(EnumType.STRING) @Column(name = "tipo_descuento", nullable = false, length = 20)
    private TipoDescuento tipoDescuento = TipoDescuento.PORCENTAJE;
    @NotNull @Positive @Column(nullable = false)
    private Integer valor;
    @NotNull @PositiveOrZero @Column(name = "monto_minimo", nullable = false)
    private Integer montoMinimo = 0;
    @NotNull @Positive @Column(name = "usos_maximos", nullable = false)
    private Integer usosMaximos = 100;
    @NotNull @PositiveOrZero @Column(name = "usos_actuales", nullable = false)
    private Integer usosActuales = 0;
    @NotNull @Column(name = "fecha_expiracion", nullable = false)
    private LocalDate fechaExpiracion;
    @Column(nullable = false)
    private Boolean activo = true;
    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public TipoDescuento getTipoDescuento() { return tipoDescuento; }
    public void setTipoDescuento(TipoDescuento tipoDescuento) { this.tipoDescuento = tipoDescuento; }
    public Integer getValor() { return valor; }
    public void setValor(Integer valor) { this.valor = valor; }
    public Integer getMontoMinimo() { return montoMinimo; }
    public void setMontoMinimo(Integer montoMinimo) { this.montoMinimo = montoMinimo; }
    public Integer getUsosMaximos() { return usosMaximos; }
    public void setUsosMaximos(Integer usosMaximos) { this.usosMaximos = usosMaximos; }
    public Integer getUsosActuales() { return usosActuales; }
    public void setUsosActuales(Integer usosActuales) { this.usosActuales = usosActuales; }
    public LocalDate getFechaExpiracion() { return fechaExpiracion; }
    public void setFechaExpiracion(LocalDate fechaExpiracion) { this.fechaExpiracion = fechaExpiracion; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}