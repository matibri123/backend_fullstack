package com.modaexpress.pagos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Entity
@Table(name = "tarjetas_guardadas")
public class TarjetaGuardada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "usuario_correo", nullable = false, length = 120)
    private String usuarioCorreo;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_tarjeta", nullable = false, length = 25)
    private MetodoPago tipoTarjeta;

    @NotBlank
    @Column(nullable = false, length = 25)
    private String marca;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String titular;

    @NotBlank
    @Column(name = "ultimos_digitos", nullable = false, length = 4)
    private String ultimosDigitos;

    @NotBlank
    @Column(name = "fecha_expiracion", nullable = false, length = 5)
    private String fechaExpiracion;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    public TarjetaGuardada() {}

    @PrePersist
    public void prePersist() {
        this.fechaCreacion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getUsuarioCorreo() { return usuarioCorreo; }
    public void setUsuarioCorreo(String usuarioCorreo) { this.usuarioCorreo = usuarioCorreo; }
    public MetodoPago getTipoTarjeta() { return tipoTarjeta; }
    public void setTipoTarjeta(MetodoPago tipoTarjeta) { this.tipoTarjeta = tipoTarjeta; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getTitular() { return titular; }
    public void setTitular(String titular) { this.titular = titular; }
    public String getUltimosDigitos() { return ultimosDigitos; }
    public void setUltimosDigitos(String ultimosDigitos) { this.ultimosDigitos = ultimosDigitos; }
    public String getFechaExpiracion() { return fechaExpiracion; }
    public void setFechaExpiracion(String fechaExpiracion) { this.fechaExpiracion = fechaExpiracion; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
}