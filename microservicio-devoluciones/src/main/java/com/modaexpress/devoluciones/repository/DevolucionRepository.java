package com.modaexpress.devoluciones.repository;

import com.modaexpress.devoluciones.model.Devolucion;
import com.modaexpress.devoluciones.model.EstadoDevolucion;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.List;

public interface DevolucionRepository
        extends Repository<Devolucion, Long> {

    Devolucion save(Devolucion devolucion);

    Optional<Devolucion> findById(Long id);

    Page<Devolucion> findAll(Pageable pageable);

    Optional<Devolucion> findByIdAndUsuarioEmail(
        Long id,
        String usuarioEmail
    );

    Page<Devolucion> findByUsuarioEmail(
        String usuarioEmail,
        Pageable pageable
    );

    Page<Devolucion> findByEstado(
        EstadoDevolucion estado,
        Pageable pageable
    );

    Page<Devolucion> findByPedidoId(
        Long pedidoId,
        Pageable pageable
    );

    Page<Devolucion> findByUsuarioEmailAndEstado(
        String usuarioEmail,
        EstadoDevolucion estado,
        Pageable pageable
    );

    List<Devolucion> findByPedidoIdAndEstadoNotIn(
        Long pedidoId,
        List<EstadoDevolucion> estados
    );

    Optional<Devolucion> findByCorrelationId(
        String correlationId
    );

    long count();

    long countByEstado(EstadoDevolucion estado);
}
