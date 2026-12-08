package com.modaexpress.resenas.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "resenas",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_resena_boleta_producto_usuario", columnNames = {"boletaId", "productoId", "usuarioCorreo"})
    }
)
public class Resena {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String productoId;

    @Column(nullable = false)
    private Long boletaId;

    @Column(nullable = false, length = 150)
    private String usuarioCorreo;

    @Column(nullable = false, length = 120)
    private String usuarioNombre;

    @Column(nullable = false)
    private Integer calificacion;

    @Column(length = 20)
    private String tallaComprada;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private CalceTalla calce;

    @Column(nullable = false, length = 1000)
    private String comentario;

    @Column(nullable = false)
    private Boolean visible = true;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;

    public Resena() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getProductoId() { return productoId; }
    public void setProductoId(String productoId) { this.productoId = productoId; }
    public Long getBoletaId() { return boletaId; }
    public void setBoletaId(Long boletaId) { this.boletaId = boletaId; }
    public String getUsuarioCorreo() { return usuarioCorreo; }
    public void setUsuarioCorreo(String usuarioCorreo) { this.usuarioCorreo = usuarioCorreo; }
    public String getUsuarioNombre() { return usuarioNombre; }
    public void setUsuarioNombre(String usuarioNombre) { this.usuarioNombre = usuarioNombre; }
    public Integer getCalificacion() { return calificacion; }
    public void setCalificacion(Integer calificacion) { this.calificacion = calificacion; }
    public String getTallaComprada() { return tallaComprada; }
    public void setTallaComprada(String tallaComprada) { this.tallaComprada = tallaComprada; }
    public CalceTalla getCalce() { return calce; }
    public void setCalce(CalceTalla calce) { this.calce = calce; }
    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario; }
    public Boolean getVisible() { return visible; }
    public void setVisible(Boolean visible) { this.visible = visible; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}