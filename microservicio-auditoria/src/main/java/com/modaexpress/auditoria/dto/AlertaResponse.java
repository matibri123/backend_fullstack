package com.modaexpress.auditoria.dto;

import com.modaexpress.auditoria.model.AlertaSeguridad;
import com.modaexpress.auditoria.model.TipoEvento;
import com.modaexpress.auditoria.model.NivelSeveridad;
import com.modaexpress.auditoria.model.EstadoAlerta;

import java.time.Instant;

public record AlertaResponse(

    Long id,
    Long eventoId,
    TipoEvento tipoEvento,
    NivelSeveridad severidad,
    EstadoAlerta estado,
    String titulo,
    String descripcion,
    String direccionIp,
    Long usuarioId,
    Integer intentosDetectados,
    Instant fechaCreacion,
    Instant fechaRevision,
    String revisadoPor,
    String observaciones

) {

    public static AlertaResponse fromEntity(
            AlertaSeguridad alerta) {

        return new AlertaResponse(
            alerta.getId(),
            alerta.getEventoOrigen().getId(),
            alerta.getTipoEvento(),
            alerta.getSeveridad(),
            alerta.getEstado(),
            alerta.getTitulo(),
            alerta.getDescripcion(),
            alerta.getDireccionIp(),
            alerta.getUsuarioId(),
            alerta.getIntentosDetectados(),
            alerta.getFechaCreacion(),
            alerta.getFechaRevision(),
            alerta.getRevisadoPor(),
            alerta.getObservaciones()
        );
    }
}