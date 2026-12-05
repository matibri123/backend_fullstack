package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.*;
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
import java.util.Map;
import java.util.Set;
import java.util.Locale;

@Service
public class DetalleDevolucionService {

    private final DetalleDevolucionRepository detalleRepository;
    private final DevolucionRepository devolucionRepository;
    private final HistorialDevolucionService historialService;
    private final EstadoDevolucionService estadoService;
    private final EntityManager entityManager;

    private static final Map<
        EstadoProductoDevuelto,
        Set<EstadoProductoDevuelto>
    > TRANSICIONES = Map.of(

        EstadoProductoDevuelto.PENDIENTE_RECEPCION,
        Set.of(
            EstadoProductoDevuelto.RECIBIDO
        ),

        EstadoProductoDevuelto.RECIBIDO,
        Set.of(
            EstadoProductoDevuelto.EN_INSPECCION
        ),

        EstadoProductoDevuelto.EN_INSPECCION,
        Set.of(
            EstadoProductoDevuelto.APTO_REPOSICION,
            EstadoProductoDevuelto.NO_APTO_REPOSICION
        ),

        EstadoProductoDevuelto.APTO_REPOSICION,
        Set.of(),

        EstadoProductoDevuelto.NO_APTO_REPOSICION,
        Set.of(),

        EstadoProductoDevuelto.REINCORPORADO_INVENTARIO,
        Set.of()
    );

    public DetalleDevolucionService(
            DetalleDevolucionRepository detalleRepository,
            DevolucionRepository devolucionRepository,
            HistorialDevolucionService historialService,
            EstadoDevolucionService estadoService,
            EntityManager entityManager) {

        this.detalleRepository = detalleRepository;
        this.devolucionRepository = devolucionRepository;
        this.historialService = historialService;
        this.estadoService = estadoService;
        this.entityManager = entityManager;
    }

    @Transactional
    public DetalleDevolucionResponse recibir(
            Long devolucionId,
            Long detalleId,
            Authentication authentication) {

        return procesarEstado(
            devolucionId,
            detalleId,
            EstadoProductoDevuelto.RECIBIDO,
            null,
            authentication
        );
    }

    @Transactional
    public DetalleDevolucionResponse inspeccionar(
            Long devolucionId,
            Long detalleId,
            InspeccionarProductoRequest request,
            Authentication authentication) {

        exigirAdministrador(authentication);

        if (request == null
                || request.estadoProducto() == null) {

            throw new OperacionInvalidaException(
                "Debe indicar el estado del producto"
            );
        }

        EstadoProductoDevuelto nuevo =
            request.estadoProducto();

        if (nuevo != EstadoProductoDevuelto.EN_INSPECCION
                && nuevo != EstadoProductoDevuelto.APTO_REPOSICION
                && nuevo != EstadoProductoDevuelto.NO_APTO_REPOSICION) {

            throw new OperacionInvalidaException(
                "Estado no permitido para inspeccion"
            );
        }

        if (request.observaciones() != null
                && request.observaciones().length() > 1000) {

            throw new OperacionInvalidaException(
                "Observaciones demasiado extensas"
            );
        }

        if (nuevo == EstadoProductoDevuelto.NO_APTO_REPOSICION
                && (request.observaciones() == null
                || request.observaciones().isBlank())) {

            throw new OperacionInvalidaException(
                "Debe indicar el motivo del resultado de inspeccion"
            );
        }

        return procesarEstado(
            devolucionId,
            detalleId,
            nuevo,
            request.observaciones(),
            authentication
        );
    }

    private DetalleDevolucionResponse procesarEstado(
            Long devolucionId,
            Long detalleId,
            EstadoProductoDevuelto nuevo,
            String observaciones,
            Authentication authentication) {

        String administrador =
            exigirAdministrador(authentication);

        if (devolucionId == null
                || devolucionId <= 0
                || detalleId == null
                || detalleId <= 0) {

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

        if (!devolucion.isCompraValidada()) {

            throw new ValidacionCompraException(
                "La compra no se encuentra validada"
            );
        }

        EstadoDevolucion estadoAnterior =
            devolucion.getEstado();

        if (estadoAnterior != EstadoDevolucion.APROBADA
                && estadoAnterior
                    != EstadoDevolucion.PRODUCTO_RECIBIDO) {

            throw new ConflictoDevolucionException(
                "La devolucion no admite recepcion o inspeccion"
            );
        }

        DetalleDevolucion detalle =
            detalleRepository
                .findByIdAndDevolucion_Id(
                    detalleId,
                    devolucionId
                )
                .orElseThrow(() ->
                    new RecursoNoEncontradoException(
                        "Detalle de devolucion no encontrado"
                    )
                );

        if (!detalle.isDetalleValidado()) {

            throw new ValidacionCompraException(
                "El producto no se encuentra validado"
            );
        }

        EstadoProductoDevuelto estadoProductoAnterior =
            detalle.getEstadoProducto();

        validarTransicionProducto(
            estadoProductoAnterior,
            nuevo
        );

        detalle.setEstadoProducto(nuevo);

        if (nuevo != EstadoProductoDevuelto.RECIBIDO) {

            detalle.setInspeccionadoPor(administrador);
            detalle.setFechaInspeccion(Instant.now());

            detalle.setObservacionesInspeccion(
                observaciones
            );
        }

        detalleRepository.save(detalle);

        entityManager.flush();

        List<DetalleDevolucion> detalles =
            detalleRepository.findByDevolucion_Id(
                devolucionId
            );

        boolean todosRecibidos =
            !detalles.isEmpty()
            && detalles.stream().allMatch(producto ->
                producto.getEstadoProducto()
                    != EstadoProductoDevuelto.PENDIENTE_RECEPCION
            );

        if (todosRecibidos
                && devolucion.getEstado()
                    == EstadoDevolucion.APROBADA) {

            estadoService.validarTransicion(
                EstadoDevolucion.APROBADA,
                EstadoDevolucion.PRODUCTO_RECIBIDO
            );

            devolucion.setEstado(
                EstadoDevolucion.PRODUCTO_RECIBIDO
            );

            devolucionRepository.save(devolucion);
        }

        String accion =
            "DETALLE_" + detalleId + "_" + nuevo.name();

        historialService.registrar(
            devolucion,
            estadoAnterior,
            devolucion.getEstado(),
            accion,
            administrador,
            "ROLE_ADMIN",
            observaciones
        );

        entityManager.flush();

        return DetalleDevolucionResponse.fromEntity(
            detalle
        );
    }

    public boolean esTransicionPermitida(
            EstadoProductoDevuelto actual,
            EstadoProductoDevuelto nuevo) {

        if (actual == null || nuevo == null) {
            return false;
        }

        return TRANSICIONES
            .getOrDefault(actual, Set.of())
            .contains(nuevo);
    }

    public void validarTransicionProducto(
            EstadoProductoDevuelto actual,
            EstadoProductoDevuelto nuevo) {

        if (!esTransicionPermitida(actual, nuevo)) {

            throw new ConflictoDevolucionException(
                "Transicion de producto no permitida desde "
                + actual
                + " hacia "
                + nuevo
            );
        }
    }

    @Transactional(readOnly = true)
    public boolean todosInspeccionados(Long devolucionId) {

        List<DetalleDevolucion> detalles =
            detalleRepository.findByDevolucion_Id(
                devolucionId
            );

        return !detalles.isEmpty()
            && detalles.stream().allMatch(detalle ->

                detalle.getEstadoProducto()
                    == EstadoProductoDevuelto.APTO_REPOSICION

                || detalle.getEstadoProducto()
                    == EstadoProductoDevuelto.NO_APTO_REPOSICION

                || detalle.getEstadoProducto()
                    == EstadoProductoDevuelto.REINCORPORADO_INVENTARIO
            );
    }

    private String exigirAdministrador(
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

        return authentication.getName()
            .toLowerCase(Locale.ROOT);
    }
}
