package com.modaexpress.inventario.service;

import com.modaexpress.inventario.dto.*;
import com.modaexpress.inventario.model.*;
import com.modaexpress.inventario.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class InventarioService {

    private final InventarioRepository inventarioRepository;
    private final ReservaStockRepository reservaRepository;
    private final MovimientoStockRepository movimientoRepository;

    public InventarioService(InventarioRepository inventarioRepository,
                             ReservaStockRepository reservaRepository,
                             MovimientoStockRepository movimientoRepository) {
        this.inventarioRepository = inventarioRepository;
        this.reservaRepository = reservaRepository;
        this.movimientoRepository = movimientoRepository;
    }

    @Transactional(readOnly = true)
    public List<InventarioResponse> listar(String productoId, String talla, String color) {
        return inventarioRepository.findAll().stream()
                .filter(i -> productoId == null || i.getProductoId().equalsIgnoreCase(productoId))
                .filter(i -> talla == null || i.getTalla().equalsIgnoreCase(talla))
                .filter(i -> color == null || i.getColor().equalsIgnoreCase(color))
                .map(InventarioResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InventarioResponse> listarPorProducto(String productoId) {
        return inventarioRepository.findByProductoId(productoId).stream()
                .map(InventarioResponse::fromEntity)
                .toList();
    }

    @Transactional
    public InventarioResponse registrarVariante(InventarioRequest req, String usuarioCorreo) {
        String colorNormalizado = (req.color() == null || req.color().isBlank())
                ? "UNICO" : req.color().trim().toUpperCase();
        String tallaNormalizada = req.talla().trim().toUpperCase();

        inventarioRepository.findByProductoIdAndTallaIgnoreCaseAndColorIgnoreCase(
                req.productoId().trim(), tallaNormalizada, colorNormalizado
        ).ifPresent(existing -> {
            throw new IllegalStateException("Ya existe inventario registrado para ese producto, talla y color.");
        });

        Inventario nuevo = new Inventario(
                req.productoId().trim(),
                tallaNormalizada,
                colorNormalizado,
                req.stockInicial(),
                req.stockMinimo()
        );
        Inventario guardado = inventarioRepository.save(nuevo);

        if (req.stockInicial() > 0) {
            movimientoRepository.save(new MovimientoStock(
                    guardado, TipoMovimiento.ENTRADA, req.stockInicial(),
                    0, req.stockInicial(), "Carga inicial de variante", usuarioCorreo
            ));
        }

        return InventarioResponse.fromEntity(guardado);
    }

    @Transactional
    public InventarioResponse ajustarStock(Long inventarioId, AjusteStockRequest req, String usuarioCorreo) {
        Inventario inv = inventarioRepository.findById(inventarioId)
                .orElseThrow(() -> new EntityNotFoundException("Registro de inventario no encontrado: " + inventarioId));

        int anterior = inv.getStockDisponible();
        int nuevo;

        switch (req.tipo()) {
            case ENTRADA, DEVOLUCION -> {
                if (req.cantidad() <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
                nuevo = anterior + req.cantidad();
            }
            case SALIDA -> {
                if (req.cantidad() <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
                if (anterior < req.cantidad()) {
                    throw new IllegalStateException("Stock disponible insuficiente para realizar la salida.");
                }
                nuevo = anterior - req.cantidad();
            }
            case AJUSTE -> nuevo = req.cantidad();
            default -> throw new IllegalArgumentException("Tipo de movimiento no permitido en ajuste manual: " + req.tipo());
        }

        inv.setStockDisponible(nuevo);
        inventarioRepository.save(inv);

        String motivo = (req.motivo() != null && !req.motivo().isBlank())
                ? req.motivo() : "Movimiento manual: " + req.tipo();

        movimientoRepository.save(new MovimientoStock(
                inv, req.tipo(), req.cantidad(), anterior, nuevo, motivo, usuarioCorreo
        ));

        return InventarioResponse.fromEntity(inv);
    }

    @Transactional
    public ReservaResponse reservar(ReservaRequest req, String usuarioCorreo) {
        ReservaStock reserva = new ReservaStock(req.referenciaOrden(), usuarioCorreo, 15);

        for (DetalleReservaRequest item : req.items()) {
            String color = (item.color() == null || item.color().isBlank())
                    ? "UNICO" : item.color().trim().toUpperCase();

            Inventario inv = inventarioRepository
                    .findByProductoIdAndTallaIgnoreCaseAndColorIgnoreCase(
                            item.productoId().trim(), item.talla().trim(), color)
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Variante sin inventario: " + item.productoId() + " (" + item.talla() + "/" + color + ")"));

            if (inv.getStockDisponible() < item.cantidad()) {
                throw new IllegalStateException("Stock insuficiente para " + item.productoId()
                        + " talla " + inv.getTalla() + ". Disponible: " + inv.getStockDisponible());
            }

            int anterior = inv.getStockDisponible();
            int nuevo = anterior - item.cantidad();

            inv.setStockDisponible(nuevo);
            inv.setStockReservado(inv.getStockReservado() + item.cantidad());
            inventarioRepository.save(inv);

            reserva.agregarDetalle(inv, item.cantidad());

            movimientoRepository.save(new MovimientoStock(
                    inv, TipoMovimiento.RESERVA, item.cantidad(), anterior, nuevo,
                    "Reserva orden " + req.referenciaOrden(), usuarioCorreo
            ));
        }

        ReservaStock guardada = reservaRepository.save(reserva);
        return ReservaResponse.fromEntity(guardada);
    }

    @Transactional
    public ReservaResponse confirmarReserva(Long reservaId, String usuarioCorreo) {
        ReservaStock reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new EntityNotFoundException("Reserva no encontrada: " + reservaId));

        if (reserva.getEstado() == EstadoReserva.CONFIRMADA) {
            return ReservaResponse.fromEntity(reserva);
        }
        if (reserva.getEstado() != EstadoReserva.ACTIVA) {
            throw new IllegalStateException("La reserva no está activa (estado actual: " + reserva.getEstado() + ")");
        }

        for (DetalleReserva detalle : reserva.getDetalles()) {
            Inventario inv = detalle.getInventario();
            inv.setStockReservado(Math.max(0, inv.getStockReservado() - detalle.getCantidad()));
            inventarioRepository.save(inv);

            movimientoRepository.save(new MovimientoStock(
                    inv, TipoMovimiento.CONFIRMACION_VENTA, detalle.getCantidad(),
                    inv.getStockDisponible(), inv.getStockDisponible(),
                    "Confirmación venta orden " + reserva.getReferenciaOrden(), usuarioCorreo
            ));
        }

        reserva.setEstado(EstadoReserva.CONFIRMADA);
        return ReservaResponse.fromEntity(reservaRepository.save(reserva));
    }

    @Transactional
    public ReservaResponse liberarReserva(Long reservaId, String usuarioCorreo) {
        ReservaStock reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new EntityNotFoundException("Reserva no encontrada: " + reservaId));

        if (reserva.getEstado() == EstadoReserva.LIBERADA || reserva.getEstado() == EstadoReserva.EXPIRADA) {
            return ReservaResponse.fromEntity(reserva);
        }
        if (reserva.getEstado() != EstadoReserva.ACTIVA) {
            throw new IllegalStateException("Solo se pueden liberar reservas activas.");
        }

        devolverUnidadesReserva(reserva, EstadoReserva.LIBERADA, "Liberación manual orden ", usuarioCorreo);
        return ReservaResponse.fromEntity(reservaRepository.save(reserva));
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void liberarReservasExpiradas() {
        List<ReservaStock> expiradas = reservaRepository
                .findByEstadoAndFechaExpiracionBefore(EstadoReserva.ACTIVA, LocalDateTime.now());

        for (ReservaStock reserva : expiradas) {
            devolverUnidadesReserva(reserva, EstadoReserva.EXPIRADA, "Expiración automática orden ", "SYSTEM");
            reservaRepository.save(reserva);
        }
    }

    private void devolverUnidadesReserva(ReservaStock reserva, EstadoReserva nuevoEstado,
                                         String prefijoMotivo, String usuarioCorreo) {
        for (DetalleReserva detalle : reserva.getDetalles()) {
            Inventario inv = detalle.getInventario();
            int anterior = inv.getStockDisponible();
            int nuevo = anterior + detalle.getCantidad();

            inv.setStockReservado(Math.max(0, inv.getStockReservado() - detalle.getCantidad()));
            inv.setStockDisponible(nuevo);
            inventarioRepository.save(inv);

            movimientoRepository.save(new MovimientoStock(
                    inv, TipoMovimiento.LIBERACION_RESERVA, detalle.getCantidad(),
                    anterior, nuevo, prefijoMotivo + reserva.getReferenciaOrden(), usuarioCorreo
            ));
        }
        reserva.setEstado(nuevoEstado);
    }

    @Transactional(readOnly = true)
    public List<InventarioResponse> obtenerAlertasStockBajo() {
        return inventarioRepository.findStockBajo().stream()
                .map(InventarioResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MovimientoResponse> listarMovimientos(Long inventarioId) {
        List<MovimientoStock> lista = (inventarioId != null)
                ? movimientoRepository.findByInventarioIdOrderByFechaDesc(inventarioId)
                : movimientoRepository.findAllByOrderByFechaDesc();

        return lista.stream().map(MovimientoResponse::fromEntity).toList();
    }
}