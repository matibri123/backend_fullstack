package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.CrearDevolucionRequest;
import com.modaexpress.devoluciones.dto.DetalleDevolucionRequest;

import com.modaexpress.devoluciones.model.EstadoDevolucion;
import com.modaexpress.devoluciones.model.TipoDevolucion;
import com.modaexpress.devoluciones.model.MotivoDevolucion;

import com.modaexpress.devoluciones.integration.CompraVerificada;
import com.modaexpress.devoluciones.integration.ProductoCompraVerificado;
import com.modaexpress.devoluciones.integration.PedidosClient;

import com.modaexpress.devoluciones.repository.DetalleDevolucionRepository;

import com.modaexpress.devoluciones.exception.*;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class ValidacionDevolucionService {

    private final PedidosClient pedidosClient;

    private final DetalleDevolucionRepository detalleRepository;

    private static final List<EstadoDevolucion>
        ESTADOS_EXCLUIDOS = List.of(
            EstadoDevolucion.RECHAZADA,
            EstadoDevolucion.CANCELADA
        );

    public ValidacionDevolucionService(
            PedidosClient pedidosClient,
            DetalleDevolucionRepository detalleRepository) {

        this.pedidosClient = pedidosClient;
        this.detalleRepository = detalleRepository;
    }

    public CompraVerificada validarSolicitud(
            CrearDevolucionRequest request,
            String usuarioEmail) {

        validarDatosSolicitud(request);

        if (usuarioEmail == null || usuarioEmail.isBlank()) {

            throw new AccesoDenegadoException(
                "Usuario no autenticado"
            );
        }

        CompraVerificada compra =
            pedidosClient.consultarCompra(
                request.pedidoId()
            );

        validarCompra(
            compra,
            request.pedidoId(),
            usuarioEmail
        );

        validarDetalles(request, compra);

        return compra;
    }

    public void validarDatosSolicitud(
            CrearDevolucionRequest request) {

        if (request == null
                || request.pedidoId() == null
                || request.pedidoId() <= 0
                || request.tipoDevolucion() == null
                || request.motivo() == null) {

            throw new OperacionInvalidaException(
                "Datos de devolucion invalidos"
            );
        }

        if (request.detalles() == null
                || request.detalles().isEmpty()
                || request.detalles().size() > 50) {

            throw new OperacionInvalidaException(
                "La solicitud debe incluir entre 1 y 50 detalles"
            );
        }

        if (request.descripcion() != null
                && request.descripcion().length() > 1000) {

            throw new OperacionInvalidaException(
                "Descripcion demasiado extensa"
            );
        }

        if (request.motivo() == MotivoDevolucion.OTRO
                && (request.descripcion() == null
                || request.descripcion().isBlank())) {

            throw new OperacionInvalidaException(
                "Debe especificar el motivo de devolucion"
            );
        }

        Set<Long> detallesRegistrados = new HashSet<>();

        for (DetalleDevolucionRequest detalle
                : request.detalles()) {

            if (detalle == null
                    || detalle.detallePedidoId() == null
                    || detalle.detallePedidoId() <= 0
                    || detalle.cantidad() == null
                    || detalle.cantidad() <= 0) {

                throw new OperacionInvalidaException(
                    "Detalle de devolucion invalido"
                );
            }

            if (!detallesRegistrados.add(
                    detalle.detallePedidoId())) {

                throw new ConflictoDevolucionException(
                    "La solicitud contiene detalles duplicados"
                );
            }

            if (detalle.tallaSolicitada() != null
                    && detalle.tallaSolicitada().length() > 30) {

                throw new OperacionInvalidaException(
                    "Talla solicitada invalida"
                );
            }

            if (request.tipoDevolucion()
                    == TipoDevolucion.CAMBIO_PRODUCTO) {

                if (detalle.tallaSolicitada() == null
                        || detalle.tallaSolicitada().isBlank()) {

                    throw new OperacionInvalidaException(
                        "Debe indicar la talla solicitada"
                    );
                }
            }
        }
    }

    public void validarCompra(
            CompraVerificada compra,
            Long pedidoId,
            String usuarioEmail) {

        if (compra == null) {

            throw new RecursoNoEncontradoException(
                "Compra no encontrada"
            );
        }

        if (!Objects.equals(compra.pedidoId(), pedidoId)) {

            throw new ServicioExternoNoDisponibleException(
                "Respuesta de pedidos inconsistente"
            );
        }

        if (usuarioEmail == null
                || usuarioEmail.isBlank()
                || compra.usuarioEmail() == null
                || !compra.usuarioEmail()
                    .equalsIgnoreCase(usuarioEmail)) {

            throw new RecursoNoEncontradoException(
                "Compra no encontrada"
            );
        }

        if (!compra.pagada()) {

            throw new ValidacionCompraException(
                "La compra no se encuentra pagada"
            );
        }

        if (compra.fechaEntrega() != null
                && compra.fechaEntrega().isAfter(Instant.now())) {

            throw new ValidacionCompraException(
                "Fecha de entrega invalida"
            );
        }

        if (compra.montoPagado() == null
                || compra.montoPagado()
                    .compareTo(BigDecimal.ZERO) <= 0) {

            throw new ValidacionCompraException(
                "Informacion de pago invalida"
            );
        }

        if (!"CLP".equals(compra.moneda())) {

            throw new ValidacionCompraException(
                "Moneda de compra no admitida"
            );
        }

        if (compra.productos() == null
                || compra.productos().isEmpty()) {

            throw new ValidacionCompraException(
                "La compra no contiene productos verificables"
            );
        }

        Set<Long> ids = new HashSet<>();

        for (ProductoCompraVerificado producto
                : compra.productos()) {

            validarProductoOriginal(producto);

            if (!ids.add(producto.detallePedidoId())) {

                throw new ServicioExternoNoDisponibleException(
                    "La compra contiene detalles inconsistentes"
                );
            }
        }
    }

    public void validarDetalles(
            CrearDevolucionRequest request,
            CompraVerificada compra) {

        BigDecimal montoTotal = BigDecimal.ZERO;

        for (DetalleDevolucionRequest detalle
                : request.detalles()) {

            ProductoCompraVerificado producto =
                obtenerProductoOriginal(
                    compra,
                    detalle.detallePedidoId()
                );

            validarCantidadDisponible(
                compra.pedidoId(),
                producto,
                detalle.cantidad()
            );

            BigDecimal monto = calcularMontoDetalle(
                producto,
                detalle.cantidad()
            );

            montoTotal = montoTotal.add(monto);
        }

        if (montoTotal.compareTo(compra.montoPagado()) > 0) {

            throw new ValidacionCompraException(
                "El monto supera el importe original pagado"
            );
        }
    }

    public ProductoCompraVerificado obtenerProductoOriginal(
            CompraVerificada compra,
            Long detallePedidoId) {

        return compra.productos()
            .stream()
            .filter(producto ->
                Objects.equals(
                    producto.detallePedidoId(),
                    detallePedidoId
                )
            )
            .findFirst()
            .orElseThrow(() ->
                new ValidacionCompraException(
                    "El producto no pertenece a la compra"
                )
            );
    }

    public void validarCantidadDisponible(
            Long pedidoId,
            ProductoCompraVerificado producto,
            Integer cantidadSolicitada) {

        validarProductoOriginal(producto);

        if (cantidadSolicitada == null
                || cantidadSolicitada <= 0) {

            throw new OperacionInvalidaException(
                "Cantidad solicitada invalida"
            );
        }

        long cantidadComprometida =
            detalleRepository.sumarCantidadComprometida(
                pedidoId,
                producto.detallePedidoId(),
                ESTADOS_EXCLUIDOS
            );

        long cantidadDisponible =
            (long) producto.cantidadComprada()
- cantidadComprometida;

        if (cantidadComprometida < 0
                || cantidadSolicitada > cantidadDisponible) {

            throw new ConflictoDevolucionException(
                "La cantidad supera las unidades disponibles"
            );
        }
    }

    public BigDecimal calcularMontoDetalle(
            ProductoCompraVerificado producto,
            Integer cantidad) {

        validarProductoOriginal(producto);

        if (cantidad == null
                || cantidad <= 0
                || cantidad > producto.cantidadComprada()) {

            throw new OperacionInvalidaException(
                "Cantidad invalida para calcular el monto"
            );
        }

        return producto.precioUnitario()
            .multiply(BigDecimal.valueOf(cantidad));
    }

    private void validarProductoOriginal(
            ProductoCompraVerificado producto) {

        if (producto == null
                || producto.detallePedidoId() == null
                || producto.detallePedidoId() <= 0
                || producto.productoId() == null
                || producto.productoId().isBlank()
                || producto.cantidadComprada() == null
                || producto.cantidadComprada() <= 0
                || producto.precioUnitario() == null
                || producto.precioUnitario()
                    .compareTo(BigDecimal.ZERO) < 0) {

            throw new ValidacionCompraException(
                "Informacion del producto original invalida"
            );
        }
    }
}