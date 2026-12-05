package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.EstadisticasDevolucionesResponse;

import com.modaexpress.devoluciones.model.EstadoDevolucion;
import com.modaexpress.devoluciones.model.EstadoReembolso;

import com.modaexpress.devoluciones.repository.DevolucionRepository;
import com.modaexpress.devoluciones.repository.ReembolsoRepository;

import com.modaexpress.devoluciones.exception.AccesoDenegadoException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

@Service
public class EstadisticasDevolucionesService {

    private final DevolucionRepository devolucionRepository;

    private final ReembolsoRepository reembolsoRepository;

    public EstadisticasDevolucionesService(
            DevolucionRepository devolucionRepository,
            ReembolsoRepository reembolsoRepository) {

        this.devolucionRepository = devolucionRepository;
        this.reembolsoRepository = reembolsoRepository;
    }

    @Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
    )
    public EstadisticasDevolucionesResponse obtenerEstadisticas(
            Authentication authentication) {

        exigirAdministrador(authentication);

        Map<EstadoDevolucion, Long> devolucionesPorEstado =
            new EnumMap<>(EstadoDevolucion.class);

        Map<EstadoReembolso, Long> reembolsosPorEstado =
            new EnumMap<>(EstadoReembolso.class);

        for (EstadoDevolucion estado
                : EstadoDevolucion.values()) {

            devolucionesPorEstado.put(
                estado,
                devolucionRepository.countByEstado(estado)
            );
        }

        for (EstadoReembolso estado
                : EstadoReembolso.values()) {

            reembolsosPorEstado.put(
                estado,
                reembolsoRepository.countByEstado(estado)
            );
        }

        long totalDevoluciones =
            devolucionesPorEstado.values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();

        BigDecimal montoTotalReembolsado =
            reembolsoRepository.sumarMontoPorEstado(
                EstadoReembolso.COMPLETADO
            );

        if (montoTotalReembolsado == null) {

            montoTotalReembolsado = BigDecimal.ZERO;
        }

        return new EstadisticasDevolucionesResponse(

            totalDevoluciones,

            devolucionesPorEstado.getOrDefault(
                EstadoDevolucion.SOLICITADA,
                0L
            ),

            devolucionesPorEstado.getOrDefault(
                EstadoDevolucion.EN_REVISION,
                0L
            ),

            devolucionesPorEstado.getOrDefault(
                EstadoDevolucion.APROBADA,
                0L
            ),

            devolucionesPorEstado.getOrDefault(
                EstadoDevolucion.RECHAZADA,
                0L
            ),

            devolucionesPorEstado.getOrDefault(
                EstadoDevolucion.PRODUCTO_RECIBIDO,
                0L
            ),

            devolucionesPorEstado.getOrDefault(
                EstadoDevolucion.EN_PROCESAMIENTO,
                0L
            ),

            devolucionesPorEstado.getOrDefault(
                EstadoDevolucion.FINALIZADA,
                0L
            ),

            devolucionesPorEstado.getOrDefault(
                EstadoDevolucion.CANCELADA,
                0L
            ),

            reembolsosPorEstado.getOrDefault(
                EstadoReembolso.PENDIENTE,
                0L
            ),

            reembolsosPorEstado.getOrDefault(
                EstadoReembolso.COMPLETADO,
                0L
            ),

            reembolsosPorEstado.getOrDefault(
                EstadoReembolso.FALLIDO,
                0L
            ),

            reembolsosPorEstado.getOrDefault(
                EstadoReembolso.EN_CONCILIACION,
                0L
            ),

            montoTotalReembolsado,

            Map.copyOf(devolucionesPorEstado),

            Map.copyOf(reembolsosPorEstado)
        );
    }

    private void exigirAdministrador(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || authentication.getName().length() > 254) {

            throw new AccesoDenegadoException(
                "Usuario no autenticado"
            );
        }

        boolean administrador =
            authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                    "ROLE_ADMIN".equals(
                        authority.getAuthority()
                    )
                );

        if (!administrador) {

            throw new AccesoDenegadoException(
                "Se requieren permisos de administrador"
            );
        }
    }
}
