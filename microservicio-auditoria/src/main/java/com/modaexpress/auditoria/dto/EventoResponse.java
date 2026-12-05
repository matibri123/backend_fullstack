package com.modaexpress.auditoria.dto;

import com.modaexpress.auditoria.model.EventoAuditoria;
import com.modaexpress.auditoria.model.TipoEvento;
import com.modaexpress.auditoria.model.NivelSeveridad;

import java.time.Instant;

public record EventoResponse(

    Long id,
    Long usuarioId,
    TipoEvento tipoEvento,
    String microservicio,
    String accion,
    String recurso,
    String resultado,
    String direccionIp,
    String correlationId,
    NivelSeveridad severidad,
    Instant fecha

) {

    public static EventoResponse fromEntity(
            EventoAuditoria evento) {

        return new EventoResponse(
            evento.getId(),
            evento.getUsuarioId(),
            evento.getTipoEvento(),
            evento.getMicroservicio(),
            evento.getAccion(),
            evento.getRecurso(),
            evento.getResultado(),
            evento.getDireccionIp(),
            evento.getCorrelationId(),
            evento.getSeveridad(),
            evento.getFecha()
        );
    }
}