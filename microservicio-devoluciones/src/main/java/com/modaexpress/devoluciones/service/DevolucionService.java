package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.*;
import com.modaexpress.devoluciones.model.*;
import com.modaexpress.devoluciones.repository.*;
import com.modaexpress.devoluciones.integration.*;
import com.modaexpress.devoluciones.exception.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DevolucionService {

    private final DevolucionRepository devolucionRepository;
    private final DetalleDevolucionRepository detalleRepository;
    private final ValidacionDevolucionService validacionService;
    private final EstadoDevolucionService estadoService;
    private final HistorialDevolucionService historialService;
    private final JdbcTemplate jdbcTemplate;
    private final EntityManager entityManager;

    public DevolucionService(
            DevolucionRepository devolucionRepository,
            DetalleDevolucionRepository detalleRepository,
            ValidacionDevolucionService validacionService,
            EstadoDevolucionService estadoService,
            HistorialDevolucionService historialService,
            JdbcTemplate jdbcTemplate,
            EntityManager entityManager) {

        this.devolucionRepository = devolucionRepository;
        this.detalleRepository = detalleRepository;
        this.validacionService = validacionService;
        this.estadoService = estadoService;
        this.historialService = historialService;
        this.jdbcTemplate = jdbcTemplate;
        this.entityManager = entityManager;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DevolucionResponse crear(
            CrearDevolucionRequest request,
            Authentication authentication) {

        exigirRol(authentication, "ROLE_CLIENTE");

        String usuarioEmail = obtenerUsuario(authentication);

        validacionService.validarDatosSolicitud(request);

        bloquearPedido(request.pedidoId());

        CompraVerificada compra =
            validacionService.validarSolicitud(
                request,
                usuarioEmail
            );

        BigDecimal montoTotal = BigDecimal.ZERO;

        List<DetalleDevolucion> detalles =
            new ArrayList<>();

        Devolucion devolucion = new Devolucion();

        devolucion.setPedidoId(request.pedidoId());
        devolucion.setUsuarioEmail(usuarioEmail);
        devolucion.setTipoDevolucion(request.tipoDevolucion());
        devolucion.setMotivo(request.motivo());
        devolucion.setDescripcion(request.descripcion());
        devolucion.setEstado(EstadoDevolucion.SOLICITADA);
        devolucion.setCompraValidada(true);

        devolucion.setCorrelationId(
            UUID.randomUUID().toString()
        );

        for (DetalleDevolucionRequest solicitado
                : request.detalles()) {

            ProductoCompraVerificado producto =
                validacionService.obtenerProductoOriginal(
                    compra,
                    solicitado.detallePedidoId()
                );

            BigDecimal montoDetalle = validarMonto(
                validacionService.calcularMontoDetalle(
                    producto,
                    solicitado.cantidad()
                )
            );

            DetalleDevolucion detalle =
                new DetalleDevolucion();

            detalle.setDevolucion(devolucion);

            detalle.setDetallePedidoId(
                producto.detallePedidoId()
            );

            detalle.setProductoId(producto.productoId());
            detalle.setNombreProducto(producto.nombreProducto());
            detalle.setTallaOriginal(producto.talla());
            detalle.setTallaSolicitada(solicitado.tallaSolicitada());
            detalle.setCantidad(solicitado.cantidad());

            detalle.setPrecioUnitarioValidado(
                validarMonto(producto.precioUnitario())
            );

            detalle.setMontoValidado(montoDetalle);
            detalle.setDetalleValidado(true);

            detalle.setEstadoProducto(
                EstadoProductoDevuelto.PENDIENTE_RECEPCION
            );

            montoTotal = montoTotal.add(montoDetalle);

            detalles.add(detalle);
        }

        montoTotal = validarMonto(montoTotal);

        if (request.tipoDevolucion()
                != TipoDevolucion.CAMBIO_PRODUCTO
                && montoTotal.signum() <= 0) {

            throw new ValidacionCompraException(
                "El monto del reembolso debe ser positivo"
            );
        }

        if (request.tipoDevolucion()
                == TipoDevolucion.REEMBOLSO_TOTAL) {

            for (ProductoCompraVerificado producto
                    : compra.productos()) {

                boolean incluido = request.detalles()
                    .stream()
                    .anyMatch(detalle ->
                        producto.detallePedidoId().equals(
                            detalle.detallePedidoId()
                        )
                        && producto.cantidadComprada().equals(
                            detalle.cantidad()
                        )
                    );

                if (!incluido) {

                    throw new ValidacionCompraException(
                        "El reembolso total requiere todos los productos"
                    );
                }
            }
        }

        BigDecimal montoComprometido =
            devolucionRepository
                .findByPedidoIdAndEstadoNotIn(
                    request.pedidoId(),
                    List.of(
                        EstadoDevolucion.RECHAZADA,
                        EstadoDevolucion.CANCELADA
                    )
                )
                .stream()
                .map(Devolucion::getMontoTotal)
                .reduce(
                    BigDecimal.ZERO,
                    BigDecimal::add
                );

        if (montoComprometido.add(montoTotal)
                .compareTo(compra.montoPagado()) > 0) {

            throw new ConflictoDevolucionException(
                "El monto acumulado supera el total pagado"
            );
        }

        devolucion.setMontoTotal(montoTotal);

        devolucion = devolucionRepository.save(devolucion);

        for (DetalleDevolucion detalle : detalles) {
            detalle.setDevolucion(devolucion);
        }

        detalleRepository.saveAll(detalles);

        historialService.registrar(
            devolucion,
            null,
            EstadoDevolucion.SOLICITADA,
            "CREAR_DEVOLUCION",
            usuarioEmail,
            "ROLE_CLIENTE",
            "Solicitud de devolucion registrada"
        );

        entityManager.flush();

        return convertirRespuesta(devolucion);
    }

    @Transactional(readOnly = true)
    public DevolucionResponse obtener(
            Long id,
            Authentication authentication) {

        Devolucion devolucion =
            buscarAutorizada(id, authentication);

        return convertirRespuesta(devolucion);
    }

    @Transactional(readOnly = true)
    public Page<DevolucionResponse> listarMisDevoluciones(
            Authentication authentication,
            EstadoDevolucion estado,
            Pageable pageable) {

        exigirRol(authentication, "ROLE_CLIENTE");

        String usuarioEmail = obtenerUsuario(authentication);

        if (estado == null) {

            return devolucionRepository
                .findByUsuarioEmail(
                    usuarioEmail,
                    pageable
                )
                .map(this::convertirRespuesta);
        }

        return devolucionRepository
            .findByUsuarioEmailAndEstado(
                usuarioEmail,
                estado,
                pageable
            )
            .map(this::convertirRespuesta);
    }

    @Transactional(readOnly = true)
    public Page<DevolucionResponse> listarTodas(
            Authentication authentication,
            EstadoDevolucion estado,
            Pageable pageable) {

        exigirRol(authentication, "ROLE_ADMIN");

        if (estado == null) {

            return devolucionRepository
                .findAll(pageable)
                .map(this::convertirRespuesta);
        }

        return devolucionRepository
            .findByEstado(estado, pageable)
            .map(this::convertirRespuesta);
    }

    @Transactional
    public DevolucionResponse revisar(
            Long id,
            RevisarDevolucionRequest request,
            Authentication authentication) {

        exigirRol(authentication, "ROLE_ADMIN");

        String administrador = obtenerUsuario(authentication);

        if (request == null || request.estado() == null) {

            throw new OperacionInvalidaException(
                "Debe indicar el estado de revision"
            );
        }

        if (request.observaciones() != null
                && request.observaciones().length() > 1000) {

            throw new OperacionInvalidaException(
                "Observaciones demasiado extensas"
            );
        }

        EstadoDevolucion nuevo = request.estado();

        if (nuevo != EstadoDevolucion.EN_REVISION
                && nuevo != EstadoDevolucion.APROBADA
                && nuevo != EstadoDevolucion.RECHAZADA) {

            throw new OperacionInvalidaException(
                "Estado no permitido para revision administrativa"
            );
        }

        Devolucion devolucion = buscarConBloqueo(id);

        EstadoDevolucion anterior = devolucion.getEstado();

        estadoService.validarTransicion(anterior, nuevo);

        if (nuevo == EstadoDevolucion.APROBADA
                && !devolucion.isCompraValidada()) {

            throw new ValidacionCompraException(
                "La compra debe estar validada"
            );
        }

        if (nuevo == EstadoDevolucion.RECHAZADA
                && (request.observaciones() == null
                || request.observaciones().isBlank())) {

            throw new OperacionInvalidaException(
                "Debe indicar el motivo del rechazo"
            );
        }

        devolucion.setEstado(nuevo);
        devolucion.setRevisadoPor(administrador);

        devolucion.setObservacionesAdministrativas(
            request.observaciones()
        );

        if (estadoService.esEstadoFinal(nuevo)) {
            devolucion.setFechaResolucion(Instant.now());
        }

        devolucionRepository.save(devolucion);

        historialService.registrar(
            devolucion,
            anterior,
            nuevo,
            "REVISAR_DEVOLUCION",
            administrador,
            "ROLE_ADMIN",
            request.observaciones()
        );

        entityManager.flush();

        return convertirRespuesta(devolucion);
    }

    @Transactional
    public DevolucionResponse cancelar(
            Long id,
            CancelarDevolucionRequest request,
            Authentication authentication) {

        String usuario = obtenerUsuario(authentication);

        boolean administrador =
            tieneRol(authentication, "ROLE_ADMIN");

        if (!administrador) {
            exigirRol(authentication, "ROLE_CLIENTE");
        }

        if (request == null
                || request.motivo() == null
                || request.motivo().isBlank()
                || request.motivo().length() > 500) {

            throw new OperacionInvalidaException(
                "Debe indicar un motivo de cancelacion valido"
            );
        }

        Devolucion devolucion = buscarConBloqueo(id);

        if (!administrador
                && !usuario.equalsIgnoreCase(
                    devolucion.getUsuarioEmail())) {

            throw new RecursoNoEncontradoException(
                "Devolucion no encontrada"
            );
        }

        EstadoDevolucion anterior = devolucion.getEstado();

        estadoService.validarTransicion(
            anterior,
            EstadoDevolucion.CANCELADA
        );

        boolean recepcionIniciada = detalleRepository
            .findByDevolucion_Id(id)
            .stream()
            .anyMatch(detalle ->
                detalle.getEstadoProducto()
                    != EstadoProductoDevuelto.PENDIENTE_RECEPCION
            );

        if (recepcionIniciada) {

            throw new ConflictoDevolucionException(
                "No se puede cancelar una recepcion iniciada"
            );
        }

        devolucion.setEstado(EstadoDevolucion.CANCELADA);
        devolucion.setFechaResolucion(Instant.now());

        devolucionRepository.save(devolucion);

        historialService.registrar(
            devolucion,
            anterior,
            EstadoDevolucion.CANCELADA,
            "CANCELAR_DEVOLUCION",
            usuario,
            administrador ? "ROLE_ADMIN" : "ROLE_CLIENTE",
            request.motivo()
        );

        entityManager.flush();

        return convertirRespuesta(devolucion);
    }

    private void bloquearPedido(Long pedidoId) {

        jdbcTemplate.update(
            """
            INSERT INTO bloqueos_pedido (pedido_id)
            VALUES (?)
            ON DUPLICATE KEY UPDATE pedido_id = pedido_id
            """,
            pedidoId
        );
    }

    private Devolucion buscarConBloqueo(Long id) {

        if (id == null || id <= 0) {

            throw new OperacionInvalidaException(
                "Identificador de devolucion invalido"
            );
        }

        Devolucion devolucion = entityManager.find(
            Devolucion.class,
            id,
            LockModeType.PESSIMISTIC_WRITE
        );

        if (devolucion == null) {

            throw new RecursoNoEncontradoException(
                "Devolucion no encontrada"
            );
        }

        return devolucion;
    }

    private Devolucion buscarAutorizada(
            Long id,
            Authentication authentication) {

        String usuario = obtenerUsuario(authentication);

        if (id == null || id <= 0) {

            throw new OperacionInvalidaException(
                "Identificador de devolucion invalido"
            );
        }

        if (tieneRol(authentication, "ROLE_ADMIN")) {

            return devolucionRepository
                .findById(id)
                .orElseThrow(() ->
                    new RecursoNoEncontradoException(
                        "Devolucion no encontrada"
                    )
                );
        }

        exigirRol(authentication, "ROLE_CLIENTE");

        return devolucionRepository
            .findByIdAndUsuarioEmail(id, usuario)
            .orElseThrow(() ->
                new RecursoNoEncontradoException(
                    "Devolucion no encontrada"
                )
            );
    }

    private DevolucionResponse convertirRespuesta(
            Devolucion devolucion) {

        List<DetalleDevolucionResponse> detalles =
            detalleRepository
                .findByDevolucion_Id(devolucion.getId())
                .stream()
                .map(DetalleDevolucionResponse::fromEntity)
                .toList();

        return DevolucionResponse.fromEntity(
            devolucion,
            detalles
        );
    }

    private BigDecimal validarMonto(BigDecimal monto) {

        if (monto == null || monto.signum() < 0) {

            throw new ValidacionCompraException(
                "Monto monetario invalido"
            );
        }

        try {

            BigDecimal normalizado =
                monto.setScale(2, RoundingMode.UNNECESSARY);

            if (normalizado.precision() > 19) {

                throw new ValidacionCompraException(
                    "Monto fuera del limite permitido"
                );
            }

            return normalizado;

        } catch (ArithmeticException exception) {

            throw new ValidacionCompraException(
                "Precision monetaria invalida"
            );
        }
    }

    private String obtenerUsuario(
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

        return authentication.getName()
            .toLowerCase(Locale.ROOT);
    }

    private boolean tieneRol(
            Authentication authentication,
            String rol) {

        obtenerUsuario(authentication);

        return authentication.getAuthorities()
            .stream()
            .anyMatch(authority ->
                rol.equals(authority.getAuthority())
            );
    }

    private void exigirRol(
            Authentication authentication,
            String rol) {

        if (!tieneRol(authentication, rol)) {

            throw new AccesoDenegadoException(
                "Permisos insuficientes"
            );
        }
    }
}
