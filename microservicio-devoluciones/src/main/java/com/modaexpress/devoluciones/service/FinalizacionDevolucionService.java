package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.DevolucionResponse;
import com.modaexpress.devoluciones.dto.DetalleDevolucionResponse;
import com.modaexpress.devoluciones.model.*;
import com.modaexpress.devoluciones.repository.*;
import com.modaexpress.devoluciones.exception.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.time.Instant;
import java.util.List;

@Service
public class FinalizacionDevolucionService {

    private final DevolucionRepository devolucionRepository;
    private final DetalleDevolucionRepository detalleRepository;
    private final ReembolsoRepository reembolsoRepository;
    private final EstadoDevolucionService estadoService;
    private final HistorialDevolucionService historialService;
    private final EntityManager entityManager;

    public FinalizacionDevolucionService(
            DevolucionRepository devolucionRepository,
            DetalleDevolucionRepository detalleRepository,
            ReembolsoRepository reembolsoRepository,
            EstadoDevolucionService estadoService,
            HistorialDevolucionService historialService,
            EntityManager entityManager) {

        this.devolucionRepository = devolucionRepository;
        this.detalleRepository = detalleRepository;
        this.reembolsoRepository = reembolsoRepository;
        this.estadoService = estadoService;
        this.historialService = historialService;
        this.entityManager = entityManager;
    }

    @Transactional
    public DevolucionResponse finalizar(
            Long devolucionId,
            Authentication authentication) {

        String responsable = exigirAdministrador(authentication);

        if (devolucionId == null || devolucionId <= 0) {

            throw new OperacionInvalidaException(
                "Identificador de devolucion invalido"
            );
        }

        Devolucion devolucion = entityManager.find(
            Devolucion.class,
            devolucionId,
            LockModeType.PESSIMISTIC_WRITE
        );

        if (devolucion == null) {

            throw new RecursoNoEncontradoException(
                "Devolucion no encontrada"
            );
        }

        List<DetalleDevolucion> detalles =
            detalleRepository.findByDevolucion_Id(devolucionId);

        if (devolucion.getEstado()
                == EstadoDevolucion.FINALIZADA) {

            return convertir(devolucion, detalles);
        }

        estadoService.validarTransicion(
            devolucion.getEstado(),
            EstadoDevolucion.FINALIZADA
        );

        if (!devolucion.isCompraValidada()) {

            throw new ConflictoDevolucionException(
                "La compra no ha sido validada"
            );
        }

        if (detalles.isEmpty()) {

            throw new ConflictoDevolucionException(
                "La devolucion no contiene productos"
            );
        }

        boolean productosResueltos = detalles.stream()
            .allMatch(detalle ->
                detalle.isDetalleValidado()
                && (
                    detalle.getEstadoProducto()
                        == EstadoProductoDevuelto.REINCORPORADO_INVENTARIO
                    || detalle.getEstadoProducto()
                        == EstadoProductoDevuelto.NO_APTO_REPOSICION
                )
            );

        if (!productosResueltos) {

            throw new ConflictoDevolucionException(
                "Existen productos pendientes de resolucion"
            );
        }

        if (devolucion.getTipoDevolucion()
                == TipoDevolucion.CAMBIO_PRODUCTO) {

            throw new ConflictoDevolucionException(
                "El cambio de producto requiere confirmacion"
            );
        }

        Reembolso reembolso = reembolsoRepository
            .findByDevolucion_Id(devolucionId)
            .orElseThrow(() ->
                new ConflictoDevolucionException(
                    "La devolucion no tiene reembolso autorizado"
                )
            );

        if (reembolso.getEstado()
                != EstadoReembolso.COMPLETADO) {

            throw new ConflictoDevolucionException(
                "El reembolso no se encuentra completado"
            );
        }

        EstadoDevolucion estadoAnterior =
            devolucion.getEstado();

        devolucion.setEstado(
            EstadoDevolucion.FINALIZADA
        );

        devolucion.setFechaResolucion(
            Instant.now()
        );

        devolucionRepository.save(devolucion);

        historialService.registrar(
            devolucion,
            estadoAnterior,
            EstadoDevolucion.FINALIZADA,
            "FINALIZAR_DEVOLUCION",
            responsable,
            "ROLE_ADMIN",
            "Productos y reembolso resueltos"
        );

        entityManager.flush();

        return convertir(devolucion, detalles);
    }

    private DevolucionResponse convertir(
            Devolucion devolucion,
            List<DetalleDevolucion> detalles) {

        return DevolucionResponse.fromEntity(
            devolucion,
            detalles.stream()
                .map(DetalleDevolucionResponse::fromEntity)
                .toList()
        );
    }

    private String exigirAdministrador(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || authentication.getName().length() > 254
                || authentication.getAuthorities().stream()
                    .noneMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority()))) {

            throw new AccesoDenegadoException(
                "Se requieren permisos de administrador"
            );
        }

        return authentication.getName();
    }
}
