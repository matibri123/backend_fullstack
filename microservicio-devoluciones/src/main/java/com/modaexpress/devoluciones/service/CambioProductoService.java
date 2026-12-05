package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.*;
import com.modaexpress.devoluciones.model.*;
import com.modaexpress.devoluciones.repository.*;
import com.modaexpress.devoluciones.integration.CambiosClient;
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

import java.time.Instant;
import java.util.List;

@Service
public class CambioProductoService {

    private final DevolucionRepository devolucionRepository;
    private final DetalleDevolucionRepository detalleRepository;
    private final ReembolsoRepository reembolsoRepository;
    private final EstadoDevolucionService estadoService;
    private final HistorialDevolucionService historialService;
    private final CambiosClient cambiosClient;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    public CambioProductoService(
            DevolucionRepository devolucionRepository,
            DetalleDevolucionRepository detalleRepository,
            ReembolsoRepository reembolsoRepository,
            EstadoDevolucionService estadoService,
            HistorialDevolucionService historialService,
            CambiosClient cambiosClient,
            EntityManager entityManager,
            PlatformTransactionManager transactionManager) {

        this.devolucionRepository = devolucionRepository;
        this.detalleRepository = detalleRepository;
        this.reembolsoRepository = reembolsoRepository;
        this.estadoService = estadoService;
        this.historialService = historialService;
        this.cambiosClient = cambiosClient;
        this.entityManager = entityManager;
        this.transactionTemplate =
            new TransactionTemplate(transactionManager);
    }

    @Transactional(propagation = Propagation.NEVER)
    public DevolucionResponse procesar(
            Long devolucionId,
            Authentication authentication) {

        String responsable = exigirAdministrador(authentication);

        OperacionCambio operacion =
            transactionTemplate.execute(status -> {

                Devolucion devolucion =
                    buscarConBloqueo(devolucionId);

                validarTipo(devolucion);

                List<DetalleDevolucion> detalles =
                    detalleRepository.findByDevolucion_Id(
                        devolucionId
                    );

                if (devolucion.getEstado()
                        == EstadoDevolucion.FINALIZADA) {

                    return new OperacionCambio(
                        null,
                        List.of(),
                        null,
                        convertir(devolucion, detalles)
                    );
                }

                validarCambio(devolucion, detalles);

                if (devolucion.getEstado()
                        == EstadoDevolucion.PRODUCTO_RECIBIDO) {

                    estadoService.validarTransicion(
                        EstadoDevolucion.PRODUCTO_RECIBIDO,
                        EstadoDevolucion.EN_PROCESAMIENTO
                    );

                    devolucion.setEstado(
                        EstadoDevolucion.EN_PROCESAMIENTO
                    );

                    devolucionRepository.save(devolucion);

                    historialService.registrar(
                        devolucion,
                        EstadoDevolucion.PRODUCTO_RECIBIDO,
                        EstadoDevolucion.EN_PROCESAMIENTO,
                        "INICIAR_CAMBIO_PRODUCTO",
                        responsable,
                        "ROLE_ADMIN",
                        "Cambio pendiente de confirmacion"
                    );
                }

                List<CambiosClient.ProductoCambio> productos =
                    detalles.stream()
                        .map(detalle ->
                            new CambiosClient.ProductoCambio(
                                detalle.getId(),
                                detalle.getProductoId(),
                                detalle.getTallaSolicitada(),
                                detalle.getCantidad()
                            )
                        )
                        .toList();

                entityManager.flush();

                return new OperacionCambio(
                    devolucion.getPedidoId(),
                    productos,
                    "cambio-" + devolucion.getCorrelationId(),
                    null
                );
            });

        if (operacion.respuesta() != null) {
            return operacion.respuesta();
        }

        CambiosClient.ResultadoCambio resultado;

        try {

            resultado = cambiosClient.procesarCambio(
                devolucionId,
                operacion.pedidoId(),
                operacion.productos(),
                operacion.claveIdempotencia()
            );

        } catch (RuntimeException exception) {

            throw new ServicioExternoNoDisponibleException(
                "No fue posible confirmar el cambio"
            );
        }

        if (resultado != null
                && resultado.estado()
                    == CambiosClient.EstadoCambio.RECHAZADO) {

            throw new ConflictoDevolucionException(
                "El cambio de producto fue rechazado"
            );
        }

        if (resultado == null
                || resultado.estado()
                    != CambiosClient.EstadoCambio.CONFIRMADO
                || resultado.referenciaExterna() == null
                || resultado.referenciaExterna().isBlank()
                || resultado.referenciaExterna().length() > 150) {

            throw new ServicioExternoNoDisponibleException(
                "El cambio requiere confirmacion"
            );
        }

        return transactionTemplate.execute(status -> {

            Devolucion devolucion =
                buscarConBloqueo(devolucionId);

            validarTipo(devolucion);

            List<DetalleDevolucion> detalles =
                detalleRepository.findByDevolucion_Id(
                    devolucionId
                );

            if (devolucion.getEstado()
                    == EstadoDevolucion.FINALIZADA) {

                return convertir(devolucion, detalles);
            }

            validarCambio(devolucion, detalles);

            EstadoDevolucion anterior =
                devolucion.getEstado();

            estadoService.validarTransicion(
                anterior,
                EstadoDevolucion.FINALIZADA
            );

            devolucion.setEstado(
                EstadoDevolucion.FINALIZADA
            );

            devolucion.setFechaResolucion(
                Instant.now()
            );

            devolucionRepository.save(devolucion);

            historialService.registrar(
                devolucion,
                anterior,
                EstadoDevolucion.FINALIZADA,
                "FINALIZAR_CAMBIO_PRODUCTO",
                responsable,
                "ROLE_ADMIN",
                "Referencia: " + resultado.referenciaExterna()
            );

            entityManager.flush();

            return convertir(devolucion, detalles);
        });
    }

    private void validarTipo(Devolucion devolucion) {

        if (devolucion.getTipoDevolucion()
                != TipoDevolucion.CAMBIO_PRODUCTO) {

            throw new ConflictoDevolucionException(
                "La devolucion no corresponde a un cambio"
            );
        }
    }

    private void validarCambio(
            Devolucion devolucion,
            List<DetalleDevolucion> detalles) {

        validarTipo(devolucion);

        if (!devolucion.isCompraValidada()) {

            throw new ConflictoDevolucionException(
                "La compra no ha sido validada"
            );
        }

        if (devolucion.getEstado()
                != EstadoDevolucion.PRODUCTO_RECIBIDO
                && devolucion.getEstado()
                != EstadoDevolucion.EN_PROCESAMIENTO) {

            throw new ConflictoDevolucionException(
                "Estado incompatible con el cambio"
            );
        }

        if (reembolsoRepository.existsByDevolucion_Id(
                devolucion.getId())) {

            throw new ConflictoDevolucionException(
                "Existe un reembolso asociado"
            );
        }

        if (detalles.isEmpty()) {

            throw new ConflictoDevolucionException(
                "No existen productos para cambiar"
            );
        }

        for (DetalleDevolucion detalle : detalles) {

            if (!detalle.isDetalleValidado()
                    || detalle.getTallaSolicitada() == null
                    || detalle.getTallaSolicitada().isBlank()) {

                throw new ConflictoDevolucionException(
                    "El detalle del cambio no es valido"
                );
            }

            if (detalle.getEstadoProducto()
                    != EstadoProductoDevuelto.REINCORPORADO_INVENTARIO
                    && detalle.getEstadoProducto()
                    != EstadoProductoDevuelto.NO_APTO_REPOSICION) {

                throw new ConflictoDevolucionException(
                    "Existen productos pendientes de resolucion"
                );
            }
        }
    }

    private Devolucion buscarConBloqueo(
            Long devolucionId) {

        if (devolucionId == null || devolucionId <= 0) {

            throw new OperacionInvalidaException(
                "Identificador invalido"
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

        return devolucion;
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

    private record OperacionCambio(
        Long pedidoId,
        List<CambiosClient.ProductoCambio> productos,
        String claveIdempotencia,
        DevolucionResponse respuesta
    ) {
    }
}
