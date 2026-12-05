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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Service
public class ReembolsoService {

    private final ReembolsoRepository reembolsoRepository;
    private final DevolucionRepository devolucionRepository;
    private final DetalleDevolucionRepository detalleRepository;
    private final HistorialDevolucionService historialService;
    private final EstadoDevolucionService estadoService;
    private final ValidacionDevolucionService validacionService;
    private final PedidosClient pedidosClient;
    private final PagosClient pagosClient;
    private final JdbcTemplate jdbcTemplate;
    private final EntityManager entityManager;

    private static final List<EstadoReembolso>
        ESTADOS_COMPROMETIDOS = List.of(
            EstadoReembolso.PENDIENTE,
            EstadoReembolso.EN_PROCESAMIENTO,
            EstadoReembolso.EN_CONCILIACION,
            EstadoReembolso.COMPLETADO
        );

    private static final List<EstadoReembolso>
        ESTADOS_RESERVADOS = List.of(
            EstadoReembolso.PENDIENTE,
            EstadoReembolso.EN_PROCESAMIENTO,
            EstadoReembolso.EN_CONCILIACION
        );

    public ReembolsoService(
            ReembolsoRepository reembolsoRepository,
            DevolucionRepository devolucionRepository,
            DetalleDevolucionRepository detalleRepository,
            HistorialDevolucionService historialService,
            EstadoDevolucionService estadoService,
            ValidacionDevolucionService validacionService,
            PedidosClient pedidosClient,
            PagosClient pagosClient,
            JdbcTemplate jdbcTemplate,
            EntityManager entityManager) {

        this.reembolsoRepository = reembolsoRepository;
        this.devolucionRepository = devolucionRepository;
        this.detalleRepository = detalleRepository;
        this.historialService = historialService;
        this.estadoService = estadoService;
        this.validacionService = validacionService;
        this.pedidosClient = pedidosClient;
        this.pagosClient = pagosClient;
        this.jdbcTemplate = jdbcTemplate;
        this.entityManager = entityManager;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReembolsoResponse autorizar(
            Long devolucionId,
            Authentication authentication) {

        String administrador =
            exigirAdministrador(authentication);

        Devolucion devolucion =
            buscarConBloqueo(devolucionId);

        Optional<Reembolso> existente =
            reembolsoRepository.findByDevolucion_Id(
                devolucionId
            );

        if (existente.isPresent()) {

            return ReembolsoResponse.fromEntity(
                existente.get()
            );
        }

        if (devolucion.getTipoDevolucion()
                == TipoDevolucion.CAMBIO_PRODUCTO) {

            throw new OperacionInvalidaException(
                "Un cambio de producto no genera un reembolso"
            );
        }

        if (!devolucion.isCompraValidada()) {

            throw new ValidacionCompraException(
                "La compra no se encuentra validada"
            );
        }

        if (devolucion.getEstado()
                != EstadoDevolucion.PRODUCTO_RECIBIDO) {

            throw new ConflictoDevolucionException(
                "La devolucion debe estar recibida"
            );
        }

        validarInspeccionCompleta(devolucionId);

        BigDecimal monto =
            validarMonto(devolucion.getMontoTotal());

        if (monto.signum() <= 0) {

            throw new ValidacionCompraException(
                "El monto del reembolso debe ser positivo"
            );
        }

        CompraVerificada compra =
            pedidosClient.consultarCompra(
                devolucion.getPedidoId()
            );

        validacionService.validarCompra(
            compra,
            devolucion.getPedidoId(),
            devolucion.getUsuarioEmail()
        );

        Long pagoId = compra.pagoId();

        bloquearPago(pagoId);

        PagosClient.PagoVerificado pago =
            pagosClient.consultarPago(pagoId);

        validarPago(pago, compra, monto);

        validarMontoAcumulado(
            pagoId,
            pago,
            monto
        );

        EstadoDevolucion anterior =
            devolucion.getEstado();

        estadoService.validarTransicion(
            anterior,
            EstadoDevolucion.EN_PROCESAMIENTO
        );

        Reembolso reembolso = new Reembolso();

        reembolso.setDevolucion(devolucion);
        reembolso.setPagoId(pagoId);
        reembolso.setMonto(monto);

        reembolso.setEstado(
            EstadoReembolso.PENDIENTE
        );

        reembolso.setAutorizadoPor(
            administrador
        );

        reembolso =
            reembolsoRepository.save(reembolso);

        devolucion.setEstado(
            EstadoDevolucion.EN_PROCESAMIENTO
        );

        devolucionRepository.save(devolucion);

        historialService.registrar(
            devolucion,
            anterior,
            EstadoDevolucion.EN_PROCESAMIENTO,
            "AUTORIZAR_REEMBOLSO",
            administrador,
            "ROLE_ADMIN",
            "Reembolso autorizado y pendiente de ejecucion"
        );

        entityManager.flush();

        return ReembolsoResponse.fromEntity(
            reembolso
        );
    }

    @Transactional(readOnly = true)
    public ReembolsoResponse obtenerPorDevolucion(
            Long devolucionId,
            Authentication authentication) {

        String usuario =
            obtenerUsuario(authentication);

        if (devolucionId == null
                || devolucionId <= 0) {

            throw new OperacionInvalidaException(
                "Identificador de devolucion invalido"
            );
        }

        boolean administrador =
            tieneRol(authentication, "ROLE_ADMIN");

        if (!administrador
                && !tieneRol(authentication, "ROLE_CLIENTE")) {

            throw new AccesoDenegadoException(
                "Permisos insuficientes"
            );
        }

        Devolucion devolucion =
            devolucionRepository
                .findById(devolucionId)
                .orElseThrow(() ->
                    new RecursoNoEncontradoException(
                        "Devolucion no encontrada"
                    )
                );

        if (!administrador
                && !usuario.equalsIgnoreCase(
                    devolucion.getUsuarioEmail())) {

            throw new RecursoNoEncontradoException(
                "Devolucion no encontrada"
            );
        }

        return reembolsoRepository
            .findByDevolucion_Id(devolucionId)
            .map(ReembolsoResponse::fromEntity)
            .orElseThrow(() ->
                new RecursoNoEncontradoException(
                    "Reembolso no encontrado"
                )
            );
    }

    private void validarInspeccionCompleta(
            Long devolucionId) {

        List<DetalleDevolucion> detalles =
            detalleRepository.findByDevolucion_Id(
                devolucionId
            );

        boolean inspeccionCompleta =
            !detalles.isEmpty()
            && detalles.stream().allMatch(detalle ->

                detalle.isDetalleValidado()

                && (

                    detalle.getEstadoProducto()
                        == EstadoProductoDevuelto.APTO_REPOSICION

                    || detalle.getEstadoProducto()
                        == EstadoProductoDevuelto.NO_APTO_REPOSICION

                    || detalle.getEstadoProducto()
                        == EstadoProductoDevuelto.REINCORPORADO_INVENTARIO
                )
            );

        if (!inspeccionCompleta) {

            throw new ConflictoDevolucionException(
                "Todos los productos deben estar inspeccionados"
            );
        }
    }

    private void validarPago(
            PagosClient.PagoVerificado pago,
            CompraVerificada compra,
            BigDecimal monto) {

        if (pago == null
                || !Objects.equals(
                    pago.pagoId(),
                    compra.pagoId())
                || !Objects.equals(
                    pago.pedidoId(),
                    compra.pedidoId())) {

            throw new ServicioExternoNoDisponibleException(
                "Informacion de pago inconsistente"
            );
        }

        if (!pago.pagado()) {

            throw new ValidacionCompraException(
                "El pago original no se encuentra confirmado"
            );
        }

        if (!"CLP".equals(pago.moneda())
                || !Objects.equals(
                    compra.moneda(),
                    pago.moneda())) {

            throw new ValidacionCompraException(
                "Moneda del pago invalida"
            );
        }

        BigDecimal montoOriginal =
            validarMonto(pago.montoOriginal());

        BigDecimal disponible =
            validarMonto(pago.montoDisponible());

        if (montoOriginal.compareTo(
                compra.montoPagado()) != 0) {

            throw new ServicioExternoNoDisponibleException(
                "El importe original no coincide con la compra"
            );
        }

        if (disponible.compareTo(montoOriginal) > 0) {

            throw new ServicioExternoNoDisponibleException(
                "Saldo reembolsable inconsistente"
            );
        }

        if (monto.compareTo(disponible) > 0) {

            throw new ConflictoDevolucionException(
                "El monto supera el saldo reembolsable"
            );
        }
    }

    private void validarMontoAcumulado(
            Long pagoId,
            PagosClient.PagoVerificado pago,
            BigDecimal nuevoMonto) {

        BigDecimal comprometido =
            reembolsoRepository.sumarMontoPorPagoYEstados(
                pagoId,
                ESTADOS_COMPROMETIDOS
            );

        BigDecimal reservado =
            reembolsoRepository.sumarMontoPorPagoYEstados(
                pagoId,
                ESTADOS_RESERVADOS
            );

        comprometido = validarMonto(comprometido);
        reservado = validarMonto(reservado);

        if (comprometido.add(nuevoMonto)
                .compareTo(pago.montoOriginal()) > 0) {

            throw new ConflictoDevolucionException(
                "Los reembolsos acumulados superan el pago original"
            );
        }

        if (reservado.add(nuevoMonto)
                .compareTo(pago.montoDisponible()) > 0) {

            throw new ConflictoDevolucionException(
                "El saldo disponible tiene importes reservados"
            );
        }
    }

    private void bloquearPago(Long pagoId) {

        jdbcTemplate.update(
            """
            INSERT INTO bloqueos_pago (pago_id)
            VALUES (?)
            ON DUPLICATE KEY UPDATE pago_id = pago_id
            """,
            pagoId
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

    private BigDecimal validarMonto(BigDecimal monto) {

        if (monto == null || monto.signum() < 0) {

            throw new ValidacionCompraException(
                "Monto monetario invalido"
            );
        }

        try {

            BigDecimal normalizado =
                monto.setScale(
                    2,
                    RoundingMode.UNNECESSARY
                );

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

    private String exigirAdministrador(
            Authentication authentication) {

        String usuario =
            obtenerUsuario(authentication);

        if (!tieneRol(authentication, "ROLE_ADMIN")) {

            throw new AccesoDenegadoException(
                "Se requieren permisos de administrador"
            );
        }

        return usuario;
    }
}
