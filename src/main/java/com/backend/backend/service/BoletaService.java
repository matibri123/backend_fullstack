package com.backend.backend.service;

import com.backend.backend.client.InventarioClient;
import com.backend.backend.client.InventarioClient.ItemReservaPayload;
import com.backend.backend.client.InventarioClient.ReservaRespuesta;
import com.backend.backend.client.PagoClient;
import com.backend.backend.client.PagoClient.PagoRespuesta;
import com.backend.backend.dto.BoletaRequest;
import com.backend.backend.dto.BoletaResponse;
import com.backend.backend.dto.DetalleBoletaRequest;
import com.backend.backend.model.*;
import com.backend.backend.repository.BoletaRepository;
import com.backend.backend.repository.ProductoRepository;
import com.backend.backend.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class BoletaService {

    public static final int COSTO_ENVIO_FIJO = 3500;

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioClient inventarioClient;
    private final PagoClient pagoClient;

    public BoletaService(
            BoletaRepository boletaRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            InventarioClient inventarioClient,
            PagoClient pagoClient) {
        this.boletaRepository = boletaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.inventarioClient = inventarioClient;
        this.pagoClient = pagoClient;
    }

    @Transactional
    public BoletaResponse crear(BoletaRequest request, String correoUsuario) {
        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario autenticado no encontrado"
                ));

        List<ItemReservaPayload> itemsAReservar = new ArrayList<>();
        Map<String, Producto> productosCache = new HashMap<>();
        int subtotalCalculado = 0;

        for (DetalleBoletaRequest item : request.items()) {
            if (item.cantidad() == null || item.cantidad() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor a 0");
            }
            String prodId = item.productoId().trim();
            Producto producto = productosCache.computeIfAbsent(prodId, id ->
                    productoRepository.findById(id)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Producto no encontrado: " + id
                            ))
            );

            String tallaNorm = item.talla().trim().toUpperCase(Locale.ROOT);
            String colorNorm = (item.color() == null || item.color().isBlank())
                    ? "UNICO" : item.color().trim().toUpperCase(Locale.ROOT);

            itemsAReservar.add(new ItemReservaPayload(prodId, tallaNorm, colorNorm, item.cantidad()));
            subtotalCalculado += producto.getPrecio() * item.cantidad();
        }

        int envio = itemsAReservar.isEmpty() ? 0 : COSTO_ENVIO_FIJO;
        int totalACobrar = subtotalCalculado + envio;
        String referenciaOrden = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);

        // 1. Reservar stock en microservicio-inventario (8083)
        ReservaRespuesta reserva = inventarioClient.reservar(referenciaOrden, itemsAReservar);

        PagoRespuesta pago = null;
        try {
            // 2. Procesar pago en microservicio-pagos (8084)
            pago = pagoClient.procesarPago(
                    referenciaOrden,
                    totalACobrar,
                    request.metodoPago(),
                    request.ultimosDigitos(),
                    request.cvv(),
                    request.forzarRechazo()
            );

            // 3. Persistir la boleta en el backend principal (8081)
            Boleta boleta = new Boleta();
            boleta.setUsuario(usuario);
            boleta.setFecha(LocalDateTime.now());
            boleta.setEstado(EstadoBoleta.PAGADA);

            for (ItemReservaPayload item : itemsAReservar) {
                Producto producto = productosCache.get(item.productoId());

                producto.setStock(Math.max(0, producto.getStock() - item.cantidad()));
                productoRepository.save(producto);

                int precioUnitario = producto.getPrecio();
                DetalleBoleta detalle = new DetalleBoleta();
                detalle.setProducto(producto);
                detalle.setTalla(item.talla());
                detalle.setColor(item.color());
                detalle.setCantidad(item.cantidad());
                detalle.setPrecioUnitario(precioUnitario);
                detalle.setSubtotal(precioUnitario * item.cantidad());

                boleta.agregarDetalle(detalle);
            }

            boleta.setSubtotal(subtotalCalculado);
            boleta.setEnvio(envio);
            boleta.setTotal(totalACobrar);

            Boleta guardada = boletaRepository.save(boleta);

            // 4. Confirmar reserva de stock en 8083 y vincular boletaId al pago en 8084
            inventarioClient.confirmarReserva(reserva.id());
            pagoClient.asociarBoleta(pago.id(), guardada.getId());

            return BoletaResponse.fromEntity(guardada);
        } catch (RuntimeException ex) {
            // Compensación Saga: reembolsar pago si ya había sido aprobado y liberar stock reservado
            if (pago != null && pago.id() != null) {
                pagoClient.reembolsarPorId(pago.id(), "Reembolso automático por error al generar la orden");
            }
            inventarioClient.liberarReserva(reserva.id());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<BoletaResponse> listarMisBoletas(String correoUsuario) {
        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario autenticado no encontrado"
                ));

        return boletaRepository.findByUsuarioIdOrderByFechaDesc(usuario.getId())
                .stream()
                .map(BoletaResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BoletaResponse> listarTodas() {
        return boletaRepository.findAllByOrderByFechaDesc()
                .stream()
                .map(BoletaResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public BoletaResponse buscarPorId(Long id, String correoUsuario) {
        Boleta boleta = obtenerEntidadPorId(id);

        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario autenticado no encontrado"
                ));

        if (usuario.getRol() == Rol.CLIENTE
                && !boleta.getUsuario().getId().equals(usuario.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permiso para consultar una boleta de otro usuario"
            );
        }

        return BoletaResponse.fromEntity(boleta);
    }

    @Transactional
    public BoletaResponse cambiarEstado(Long id, EstadoBoleta nuevoEstado) {
        Boleta boleta = obtenerEntidadPorId(id);
        EstadoBoleta estadoActual = boleta.getEstado();

        if ((estadoActual == EstadoBoleta.CANCELADA || estadoActual == EstadoBoleta.DEVUELTA)
                && nuevoEstado != estadoActual) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede cambiar el estado de una boleta que ya fue "
                            + estadoActual.name().toLowerCase()
            );
        }

        if (nuevoEstado == EstadoBoleta.DEVUELTA && estadoActual != EstadoBoleta.DEVUELTA) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Use el endpoint /devolver para registrar una devolución"
            );
        }

        if (nuevoEstado == EstadoBoleta.CANCELADA && estadoActual != EstadoBoleta.CANCELADA) {
            compensarOrden(boleta, "Cancelación de Boleta #" + boleta.getId());
        }

        boleta.setEstado(nuevoEstado);
        Boleta actualizada = boletaRepository.save(boleta);
        return BoletaResponse.fromEntity(actualizada);
    }

    @Transactional
    public void eliminar(Long id) {
        Boleta boleta = obtenerEntidadPorId(id);

        if (boleta.getEstado() != EstadoBoleta.CANCELADA && boleta.getEstado() != EstadoBoleta.DEVUELTA) {
            compensarOrden(boleta, "Eliminación de Boleta #" + boleta.getId());
        }

        boletaRepository.delete(boleta);
    }

    @Transactional
    public BoletaResponse devolverBoleta(Long boletaId, String correoUsuario, boolean esAdmin) {
        Boleta boleta = boletaRepository.findById(boletaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Boleta no encontrada"));

        if (!esAdmin && !boleta.getUsuario().getCorreo().equalsIgnoreCase(correoUsuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes devolver una boleta de otro usuario");
        }

        EstadoBoleta estadoAnterior = boleta.getEstado();
        if (estadoAnterior == EstadoBoleta.CANCELADA || estadoAnterior == EstadoBoleta.DEVUELTA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La boleta ya fue " + estadoAnterior.name().toLowerCase() + " y su stock ya fue repuesto.");
        }

        compensarOrden(boleta, "Devolución de Boleta #" + boleta.getId());

        boleta.setEstado(EstadoBoleta.DEVUELTA);
        return BoletaResponse.fromEntity(boletaRepository.save(boleta));
    }

    private void compensarOrden(Boleta boleta, String motivo) {
        // 1. Reponer stock en microservicio-inventario (8083) y catálogo local
        for (DetalleBoleta detalle : boleta.getDetalles()) {
            Producto producto = detalle.getProducto();
            String color = detalle.getColor() != null ? detalle.getColor() : "UNICO";

            inventarioClient.reponerStock(
                    producto.getId(),
                    detalle.getTalla(),
                    color,
                    detalle.getCantidad(),
                    motivo
            );

            producto.setStock(producto.getStock() + detalle.getCantidad());
            productoRepository.save(producto);
        }

        // 2. Reembolsar pago en microservicio-pagos (8084)
        pagoClient.reembolsarPorBoleta(boleta.getId(), motivo);
    }

    private Boleta obtenerEntidadPorId(Long id) {
        return boletaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Boleta no encontrada con ID: " + id
                ));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> generarReporteVentas() {
        List<Boleta> todas = boletaRepository.findAll();

        long ventasValidas = 0;
        long ventasDevueltas = 0;
        long ventasCanceladas = 0;
        long totalRecaudado = 0;
        long totalDevuelto = 0;

        for (Boleta b : todas) {
            if (b.getEstado() == EstadoBoleta.DEVUELTA) {
                ventasDevueltas++;
                totalDevuelto += b.getTotal();
            } else if (b.getEstado() == EstadoBoleta.CANCELADA) {
                ventasCanceladas++;
            } else {
                ventasValidas++;
                totalRecaudado += b.getTotal();
            }
        }

        long ticketPromedio = ventasValidas > 0 ? Math.round((double) totalRecaudado / ventasValidas) : 0;

        Map<String, Object> reporte = new HashMap<>();
        reporte.put("totalBoletas", todas.size());
        reporte.put("ventasValidas", ventasValidas);
        reporte.put("ventasDevueltas", ventasDevueltas);
        reporte.put("ventasCanceladas", ventasCanceladas);
        reporte.put("totalRecaudado", totalRecaudado);
        reporte.put("totalDevuelto", totalDevuelto);
        reporte.put("ticketPromedio", ticketPromedio);
        return reporte;
    }
}