package com.modaexpress.devoluciones.repository;

import com.modaexpress.devoluciones.model.HistorialDevolucion;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface HistorialDevolucionRepository
        extends Repository<HistorialDevolucion, Long> {

    HistorialDevolucion save(
        HistorialDevolucion historial
    );

    Page<HistorialDevolucion> findByDevolucion_Id(
        Long devolucionId,
        Pageable pageable
    );

    Page<HistorialDevolucion> findByResponsable(
        String responsable,
        Pageable pageable
    );

    Page<HistorialDevolucion> findByCorrelationId(
        String correlationId,
        Pageable pageable
    );

    long countByDevolucion_Id(
        Long devolucionId
    );
}
