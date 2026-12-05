package com.modaexpress.devoluciones.repository;

import com.modaexpress.devoluciones.model.Reembolso;
import com.modaexpress.devoluciones.model.EstadoReembolso;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ReembolsoRepository
        extends Repository<Reembolso, Long> {

    Reembolso save(Reembolso reembolso);

    Optional<Reembolso> findById(Long id);

    Optional<Reembolso> findByDevolucion_Id(
        Long devolucionId
    );

    Optional<Reembolso> findByClaveIdempotencia(
        String claveIdempotencia
    );

    boolean existsByDevolucion_Id(
        Long devolucionId
    );

    Page<Reembolso> findAll(Pageable pageable);

    Page<Reembolso> findByEstado(
        EstadoReembolso estado,
        Pageable pageable
    );

    List<Reembolso> findByPagoId(Long pagoId);

    long countByEstado(EstadoReembolso estado);

    @Query("""
        SELECT COALESCE(SUM(r.monto), 0)
        FROM Reembolso r
        WHERE r.pagoId = :pagoId
        AND r.estado IN :estados
        """)
    BigDecimal sumarMontoPorPagoYEstados(
        @Param("pagoId") Long pagoId,
        @Param("estados") List<EstadoReembolso> estados
    );

    @Query("""
        SELECT COALESCE(SUM(r.monto), 0)
        FROM Reembolso r
        WHERE r.estado = :estado
        """)
    BigDecimal sumarMontoPorEstado(
        @Param("estado") EstadoReembolso estado
    );
}
