package com.modaexpress.auditoria.repository;

import com.modaexpress.auditoria.model.AlertaSeguridad;
import com.modaexpress.auditoria.model.EstadoAlerta;
import com.modaexpress.auditoria.model.NivelSeveridad;
import com.modaexpress.auditoria.model.TipoEvento;

import org.springframework.data.repository.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Optional;

public interface AlertaSeguridadRepository
        extends Repository<AlertaSeguridad, Long> {

    AlertaSeguridad save(AlertaSeguridad alerta);

    Optional<AlertaSeguridad> findById(Long id);

    Page<AlertaSeguridad> findAll(Pageable pageable);

    Page<AlertaSeguridad> findByEstado(
        EstadoAlerta estado,
        Pageable pageable
    );

    Page<AlertaSeguridad> findBySeveridad(
        NivelSeveridad severidad,
        Pageable pageable
    );

    long count();

    long countByEstado(EstadoAlerta estado);

    long countBySeveridad(NivelSeveridad severidad);

    long countByEstadoAndSeveridad(
        EstadoAlerta estado,
        NivelSeveridad severidad
    );

    boolean existsByTipoEventoAndDireccionIpAndFechaCreacionAfter(
        TipoEvento tipoEvento,
        String direccionIp,
        Instant fecha
    );

    boolean existsByTipoEventoAndUsuarioIdAndFechaCreacionAfter(
        TipoEvento tipoEvento,
        Long usuarioId,
        Instant fecha
    );
}