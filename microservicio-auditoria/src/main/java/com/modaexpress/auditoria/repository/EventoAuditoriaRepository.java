package com.modaexpress.auditoria.repository;

import com.modaexpress.auditoria.model.EventoAuditoria;
import com.modaexpress.auditoria.model.TipoEvento;
import com.modaexpress.auditoria.model.NivelSeveridad;

import org.springframework.data.repository.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Optional;

public interface EventoAuditoriaRepository
        extends Repository<EventoAuditoria, Long> {

    EventoAuditoria save(EventoAuditoria evento);

    Optional<EventoAuditoria> findById(Long id);

    Page<EventoAuditoria> findAll(Pageable pageable);

    long count();

    long countByTipoEvento(TipoEvento tipoEvento);

    long countBySeveridad(NivelSeveridad severidad);

    long countByTipoEventoAndDireccionIpAndFechaAfter(
        TipoEvento tipoEvento,
        String direccionIp,
        Instant fecha
    );

    long countByTipoEventoAndUsuarioIdAndFechaAfter(
        TipoEvento tipoEvento,
        Long usuarioId,
        Instant fecha
    );

    Page<EventoAuditoria> findByCorrelationId(
        String correlationId,
        Pageable pageable
    );

    long countByFechaAfter(Instant fecha);

    Page<EventoAuditoria> findByTipoEvento(
        TipoEvento tipoEvento,
        Pageable pageable
    );

    Page<EventoAuditoria> findBySeveridad(
        NivelSeveridad severidad,
        Pageable pageable
    );

    Page<EventoAuditoria> findByMicroservicio(
        String microservicio,
        Pageable pageable
    );
}