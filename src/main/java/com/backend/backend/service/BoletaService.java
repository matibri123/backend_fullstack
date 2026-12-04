package com.backend.backend.service;

import com.backend.backend.dto.BoletaRequest;
import com.backend.backend.dto.BoletaResponse;
import com.backend.backend.dto.DetalleBoletaRequest;
import com.backend.backend.model.Boleta;
import com.backend.backend.model.DetalleBoleta;
import com.backend.backend.model.EstadoBoleta;
import com.backend.backend.model.Producto;
import com.backend.backend.model.Rol;
import com.backend.backend.model.Usuario;
import com.backend.backend.repository.BoletaRepository;
import com.backend.backend.repository.ProductoRepository;
import com.backend.backend.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class BoletaService {

    public static final int COSTO_ENVIO_FIJO = 3500;

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public BoletaService(
            BoletaRepository boletaRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository) {
        this.boletaRepository = boletaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public BoletaResponse crear(BoletaRequest request, String correoUsuario) {
        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario autenticado no encontrado"
                ));

        Boleta boleta = new Boleta();
        boleta.setUsuario(usuario);
        boleta.setFecha(LocalDateTime.now());
        boleta.setEstado(EstadoBoleta.PAGADA);

        int subtotalAcumulado = 0;

        for (DetalleBoletaRequest item : request.items()) {
            if (item.cantidad() == null || item.cantidad() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La cantidad debe ser mayor a 0"
                );
            }

            Producto producto = productoRepository.findById(item.productoId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Producto no encontrado: " + item.productoId()
                    ));

            if (producto.getStock() < item.cantidad()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Stock insuficiente para '" + producto.getNombre()
                                + "'. Disponible: " + producto.getStock()
                                + ", solicitado: " + item.cantidad()
                );
            }

            // Descontar stock en el servidor
            producto.setStock(producto.getStock() - item.cantidad());
            productoRepository.save(producto);

            int precioUnitario = producto.getPrecio();
            int subtotalItem = precioUnitario * item.cantidad();

            DetalleBoleta detalle = new DetalleBoleta();
            detalle.setProducto(producto);
            detalle.setTalla(item.talla().trim().toUpperCase(Locale.ROOT));
            detalle.setCantidad(item.cantidad());
            detalle.setPrecioUnitario(precioUnitario);
            detalle.setSubtotal(subtotalItem);

            boleta.agregarDetalle(detalle);
            subtotalAcumulado += subtotalItem;
        }

        int envio = boleta.getDetalles().isEmpty() ? 0 : COSTO_ENVIO_FIJO;
        boleta.setSubtotal(subtotalAcumulado);
        boleta.setEnvio(envio);
        boleta.setTotal(subtotalAcumulado + envio);

        Boleta guardada = boletaRepository.save(boleta);
        return BoletaResponse.fromEntity(guardada);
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

        // Reponer stock una única vez al cancelar
        if (nuevoEstado == EstadoBoleta.CANCELADA && estadoActual != EstadoBoleta.CANCELADA) {
            reponerStockBoleta(boleta);
        }

        boleta.setEstado(nuevoEstado);
        Boleta actualizada = boletaRepository.save(boleta);
        return BoletaResponse.fromEntity(actualizada);
    }

    @Transactional
    public void eliminar(Long id) {
        Boleta boleta = obtenerEntidadPorId(id);

        if (boleta.getEstado() != EstadoBoleta.CANCELADA && boleta.getEstado() != EstadoBoleta.DEVUELTA) {
            reponerStockBoleta(boleta);
        }

        boletaRepository.delete(boleta);
    }

    private void reponerStockBoleta(Boleta boleta) {
        for (DetalleBoleta detalle : boleta.getDetalles()) {
            Producto producto = detalle.getProducto();
            producto.setStock(producto.getStock() + detalle.getCantidad());
            productoRepository.save(producto);
        }
    }

    private Boleta obtenerEntidadPorId(Long id) {
        return boletaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Boleta no encontrada con ID: " + id
                ));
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

        for (DetalleBoleta detalle : boleta.getDetalles()) {
            Producto producto = detalle.getProducto();
            producto.setStock(producto.getStock() + detalle.getCantidad());
            productoRepository.save(producto);
        }

        boleta.setEstado(EstadoBoleta.DEVUELTA);
        return BoletaResponse.fromEntity(boletaRepository.save(boleta));
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> generarReporteVentas() {
        java.util.List<Boleta> todas = boletaRepository.findAll();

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

        java.util.Map<String, Object> reporte = new java.util.HashMap<>();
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