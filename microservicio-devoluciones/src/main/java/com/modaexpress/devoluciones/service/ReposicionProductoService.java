package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.DetalleDevolucionResponse;
import com.modaexpress.devoluciones.model.*;
import com.modaexpress.devoluciones.repository.DetalleDevolucionRepository;
import com.modaexpress.devoluciones.integration.InventarioClient;
import com.modaexpress.devoluciones.exception.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ReposicionProductoService {

    private final DetalleDevolucionRepository detalleRepository;
    private final HistorialDevolucionService historialService;
    private final InventarioClient inventarioClient;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    public ReposicionProductoService(
            DetalleDevolucionRepository detalleRepository,
            HistorialDevolucionService historialService,
            InventarioClient inventarioClient,
            EntityManager entityManager,
            PlatformTransactionManager transactionManager) {

        this.detalleRepository = detalleRepository;
        this.historialService = historialService;
        this.inventarioClient = inventarioClient;
        this.entityManager = entityManager;
        this.transactionTemplate =
            new TransactionTemplate(transactionManager);
    }

    @Transactional(propagation = Propagation.NEVER)
    public DetalleDevolucionResponse reincorporar(
            Long devolucionId,
            Long detalleId,
            Authentication authentication) {

        String responsable = exigirAdministrador(authentication);

        OperacionReposicion operacion =
            transactionTemplate.execute(status -> {

                DetalleDevolucion detalle =
                    buscarDetalle(devolucionId, detalleId);

                if (detalle.getEstadoProducto()
                        == EstadoProductoDevuelto.REINCORPORADO_INVENTARIO) {

                    return new OperacionReposicion(
                        null, null, null, null,
                        DetalleDevolucionResponse.fromEntity(detalle)
                    );
                }

                validarReposicion(detalle);

                return new OperacionReposicion(
                    detalle.getProductoId(),
                    detalle.getTallaOriginal(),
                    detalle.getCantidad(),
                    "reposicion-" + devolucionId + "-" + detalleId,
                    null
                );
            });

        if (operacion.respuesta() != null) {
            return operacion.respuesta();
        }

        InventarioClient.ResultadoReposicion resultado;

        try {

            resultado = inventarioClient.reincorporarProducto(
                devolucionId,
                detalleId,
                operacion.productoId(),
                operacion.talla(),
                operacion.cantidad(),
                operacion.claveIdempotencia()
            );

        } catch (RuntimeException exception) {

            throw new ServicioExternoNoDisponibleException(
                "No fue posible confirmar la reposicion"
            );
        }

        if (resultado == null
                || resultado.estado() == null) {

            throw new ServicioExternoNoDisponibleException(
                "Resultado de reposicion desconocido"
            );
        }

        if (resultado.estado()
                == InventarioClient.EstadoReposicion.RECHAZADA) {

            throw new ConflictoDevolucionException(
                "La reposicion fue rechazada"
            );
        }

        if (resultado.estado()
                != InventarioClient.EstadoReposicion.CONFIRMADA
                || resultado.referenciaExterna() == null
                || resultado.referenciaExterna().isBlank()
                || resultado.referenciaExterna().length() > 150) {

            throw new ServicioExternoNoDisponibleException(
                "La reposicion requiere confirmacion"
            );
        }

        return transactionTemplate.execute(status -> {

            DetalleDevolucion detalle =
                buscarDetalle(devolucionId, detalleId);

            if (detalle.getEstadoProducto()
                    == EstadoProductoDevuelto.REINCORPORADO_INVENTARIO) {

                return DetalleDevolucionResponse.fromEntity(detalle);
            }

            validarReposicion(detalle);

            detalle.setEstadoProducto(
                EstadoProductoDevuelto.REINCORPORADO_INVENTARIO
            );

            detalleRepository.save(detalle);

            Devolucion devolucion = detalle.getDevolucion();

            historialService.registrar(
                devolucion,
                devolucion.getEstado(),
                devolucion.getEstado(),
                "REINCORPORAR_PRODUCTO_" + detalleId,
                responsable,
                "ROLE_ADMIN",
                "Referencia: " + resultado.referenciaExterna()
            );

            entityManager.flush();

            return DetalleDevolucionResponse.fromEntity(detalle);
        });
    }

    private void validarReposicion(
            DetalleDevolucion detalle) {

        Devolucion devolucion = detalle.getDevolucion();

        if (!devolucion.isCompraValidada()
                || !detalle.isDetalleValidado()) {

            throw new ConflictoDevolucionException(
                "La compra debe estar validada"
            );
        }

        if (devolucion.getEstado()
                != EstadoDevolucion.PRODUCTO_RECIBIDO
                && devolucion.getEstado()
                != EstadoDevolucion.EN_PROCESAMIENTO) {

            throw new ConflictoDevolucionException(
                "Estado de devolucion incompatible"
            );
        }

        if (detalle.getEstadoProducto()
                != EstadoProductoDevuelto.APTO_REPOSICION) {

            throw new ConflictoDevolucionException(
                "El producto no esta autorizado para reposicion"
            );
        }
    }

    private DetalleDevolucion buscarDetalle(
            Long devolucionId,
            Long detalleId) {

        if (devolucionId == null || devolucionId <= 0
                || detalleId == null || detalleId <= 0) {

            throw new OperacionInvalidaException(
                "Identificadores invalidos"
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

        DetalleDevolucion detalle = entityManager.find(
            DetalleDevolucion.class,
            detalleId,
            LockModeType.PESSIMISTIC_WRITE
        );

        if (detalle == null
                || !detalle.getDevolucion().getId().equals(devolucionId)) {

            throw new RecursoNoEncontradoException(
                "Detalle no encontrado"
            );
        }

        return detalle;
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

    private record OperacionReposicion(
        String productoId,
        String talla,
        Integer cantidad,
        String claveIdempotencia,
        DetalleDevolucionResponse respuesta
    ) {
    }
}