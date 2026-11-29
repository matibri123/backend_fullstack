package com.backend.backend.dto;

import com.backend.backend.model.Boleta;

import java.time.LocalDateTime;
import java.util.List;

public record BoletaResponse(

    Long id,
    Long usuarioId,
    String usuarioNombre,
    String usuarioCorreo,
    LocalDateTime fecha,
    Integer subtotal,
    Integer envio,
    Integer total,
    String estado,
    List<DetalleBoletaResponse> detalles

) {
    public static BoletaResponse fromEntity(Boleta boleta) {
        List<DetalleBoletaResponse> items = boleta.getDetalles()
                .stream()
                .map(DetalleBoletaResponse::fromEntity)
                .toList();

        return new BoletaResponse(
                boleta.getId(),
                boleta.getUsuario().getId(),
                boleta.getUsuario().getNombre(),
                boleta.getUsuario().getCorreo(),
                boleta.getFecha(),
                boleta.getSubtotal(),
                boleta.getEnvio(),
                boleta.getTotal(),
                boleta.getEstado().name(),
                items
        );
    }
}