package com.modaexpress.devoluciones.repository;

import com.modaexpress.devoluciones.model.DetalleDevolucion;
import com.modaexpress.devoluciones.model.EstadoDevolucion;
import com.modaexpress.devoluciones.model.EstadoProductoDevuelto;

import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DetalleDevolucionRepository
        extends Repository<DetalleDevolucion, Long> {

    DetalleDevolucion save(
        DetalleDevolucion detalle
    );

    List<DetalleDevolucion> saveAll(
        Iterable<DetalleDevolucion> detalles
    );

    Optional<DetalleDevolucion> findById(Long id);

    List<DetalleDevolucion> findByDevolucion_Id(
        Long devolucionId
    );

    Optional<DetalleDevolucion> findByIdAndDevolucion_Id(
        Long id,
        Long devolucionId
    );

    List<DetalleDevolucion>
        findByDevolucion_IdAndEstadoProducto(
            Long devolucionId,
            EstadoProductoDevuelto estadoProducto
        );

    boolean existsByDevolucion_IdAndDetallePedidoId(
        Long devolucionId,
        Long detallePedidoId
    );

    @Query("""
        SELECT COALESCE(SUM(d.cantidad), 0)
        FROM DetalleDevolucion d
        WHERE d.devolucion.pedidoId = :pedidoId
        AND d.detallePedidoId = :detallePedidoId
        AND d.devolucion.estado NOT IN :estadosExcluidos
        """)
    long sumarCantidadComprometida(
        @Param("pedidoId") Long pedidoId,
        @Param("detallePedidoId") Long detallePedidoId,
        @Param("estadosExcluidos")
        List<EstadoDevolucion> estadosExcluidos
    );
}
