package com.modaexpress.pagos.service;

import com.modaexpress.pagos.dto.*;
import com.modaexpress.pagos.exception.PagoRechazadoException;
import com.modaexpress.pagos.model.EstadoPago;
import com.modaexpress.pagos.model.MetodoPago;
import com.modaexpress.pagos.model.Pago;
import com.modaexpress.pagos.model.TarjetaGuardada;
import com.modaexpress.pagos.repository.PagoRepository;
import com.modaexpress.pagos.repository.TarjetaGuardadaRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class PagoService {

    private final PagoRepository pagoRepository;
    private final TarjetaGuardadaRepository tarjetaRepository;

    public PagoService(PagoRepository pagoRepository, TarjetaGuardadaRepository tarjetaRepository) {
        this.pagoRepository = pagoRepository;
        this.tarjetaRepository = tarjetaRepository;
    }

    // ==================== TARJETAS GUARDADAS POR CUENTA ====================

    @Transactional(readOnly = true)
    public List<TarjetaGuardadaResponse> listarTarjetasUsuario(String usuarioCorreo) {
        return tarjetaRepository.findByUsuarioCorreoIgnoreCaseOrderByFechaCreacionDesc(usuarioCorreo)
                .stream()
                .map(TarjetaGuardadaResponse::fromEntity)
                .toList();
    }

    @Transactional
    public TarjetaGuardadaResponse guardarTarjetaUsuario(TarjetaGuardadaRequest req, String usuarioCorreo) {
        if (req.tipoTarjeta() != MetodoPago.TARJETA_CREDITO && req.tipoTarjeta() != MetodoPago.TARJETA_DEBITO) {
            throw new IllegalArgumentException("Solo se pueden guardar tarjetas de crédito o débito.");
        }

        String soloDigitos = req.numeroTarjeta().replaceAll("\\D", "");
        if (soloDigitos.length() < 13 || soloDigitos.length() > 19) {
            throw new IllegalArgumentException("El número de tarjeta debe contener entre 13 y 19 dígitos.");
        }

        String ultimos4 = soloDigitos.substring(soloDigitos.length() - 4);
        String exp = req.fechaExpiracion().trim();
        String titularLimpio = req.titular().trim();

        var existente = tarjetaRepository
                .findFirstByUsuarioCorreoIgnoreCaseAndTipoTarjetaAndUltimosDigitosAndFechaExpiracion(
                        usuarioCorreo, req.tipoTarjeta(), ultimos4, exp);

        if (existente.isPresent()) {
            TarjetaGuardada t = existente.get();
            t.setTitular(titularLimpio);
            return TarjetaGuardadaResponse.fromEntity(tarjetaRepository.save(t));
        }

        TarjetaGuardada tarjeta = new TarjetaGuardada();
        tarjeta.setUsuarioCorreo(usuarioCorreo);
        tarjeta.setTipoTarjeta(req.tipoTarjeta());
        tarjeta.setMarca(detectarMarca(soloDigitos));
        tarjeta.setTitular(titularLimpio);
        tarjeta.setUltimosDigitos(ultimos4);
        tarjeta.setFechaExpiracion(exp);

        return TarjetaGuardadaResponse.fromEntity(tarjetaRepository.save(tarjeta));
    }

    @Transactional
    public void eliminarTarjetaUsuario(Long tarjetaId, String usuarioCorreo) {
        TarjetaGuardada tarjeta = tarjetaRepository.findByIdAndUsuarioCorreoIgnoreCase(tarjetaId, usuarioCorreo)
                .orElseThrow(() -> new EntityNotFoundException("Tarjeta guardada no encontrada."));
        tarjetaRepository.delete(tarjeta);
    }

    private String detectarMarca(String digitos) {
        if (digitos.startsWith("4")) return "VISA";
        if (digitos.startsWith("5") || digitos.startsWith("2")) return "MASTERCARD";
        if (digitos.startsWith("34") || digitos.startsWith("37")) return "AMEX";
        return "TARJETA";
    }

    // ==================== PROCESAMIENTO Y REEMBOLSOS ====================

    @Transactional(noRollbackFor = PagoRechazadoException.class)
    public PagoResponse procesarPago(PagoRequest req, String usuarioCorreo) {
        if (req.boletaId() != null) {
            var existente = pagoRepository.findFirstByBoletaIdAndEstadoOrderByFechaCreacionDesc(
                    req.boletaId(), EstadoPago.APROBADO);
            if (existente.isPresent()) {
                throw new IllegalStateException("La boleta #" + req.boletaId() + " ya tiene un pago aprobado.");
            }
        }

        String digitos = limpiarDigitos(req.ultimosDigitos());
        String cvvLimpio = req.cvv() != null ? req.cvv().replaceAll("\\D", "") : "";

        boolean esTarjeta = req.metodoPago() == MetodoPago.TARJETA_CREDITO
                || req.metodoPago() == MetodoPago.TARJETA_DEBITO;

        if (esTarjeta && !cvvLimpio.isEmpty() && cvvLimpio.length() < 3) {
            throw new IllegalArgumentException("El código de seguridad (CVV) debe tener 3 dígitos.");
        }

        boolean rechazar = Boolean.TRUE.equals(req.forzarRechazo())
                || "0000".equals(digitos)
                || "000".equals(cvvLimpio);

        Pago pago = new Pago();
        pago.setCodigoTransaccion("TRX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        pago.setBoletaId(req.boletaId());
        pago.setReferenciaOrden(req.referenciaOrden() != null ? req.referenciaOrden() : "CHECKOUT");
        pago.setUsuarioCorreo(usuarioCorreo);
        pago.setMonto(req.monto());
        pago.setMetodoPago(req.metodoPago());
        pago.setUltimosDigitos(digitos);

        if (rechazar) {
            pago.setEstado(EstadoPago.RECHAZADO);
            pago.setMensajeGateway("Transacción rechazada por el emisor del medio de pago.");
            Pago guardado = pagoRepository.save(pago);
            throw new PagoRechazadoException(
                    "El pago fue rechazado por el banco emisor. Verifica los datos de tu tarjeta o CVV.",
                    PagoResponse.fromEntity(guardado)
            );
        }

        pago.setEstado(EstadoPago.APROBADO);
        pago.setMensajeGateway("Pago autorizado exitosamente vía " + req.metodoPago().name());
        Pago guardado = pagoRepository.save(pago);
        return PagoResponse.fromEntity(guardado);
    }

    @Transactional
    public PagoResponse asociarBoleta(Long pagoId, Long boletaId, String usuarioCorreo, boolean esAdmin) {
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException("Pago no encontrado: " + pagoId));

        if (!esAdmin && !pago.getUsuarioCorreo().equalsIgnoreCase(usuarioCorreo)) {
            throw new AccessDeniedException("No tienes permiso para modificar este pago.");
        }

        pago.setBoletaId(boletaId);
        return PagoResponse.fromEntity(pagoRepository.save(pago));
    }

    @Transactional
    public PagoResponse reembolsarPorId(Long pagoId, String motivo, String usuarioCorreo, boolean esAdmin) {
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException("Pago no encontrado: " + pagoId));

        if (!esAdmin && !pago.getUsuarioCorreo().equalsIgnoreCase(usuarioCorreo)) {
            throw new AccessDeniedException("No tienes permiso para reembolsar este pago.");
        }

        return ejecutarReembolso(pago, motivo);
    }

    @Transactional
    public PagoResponse reembolsarPorBoleta(Long boletaId, String motivo, String usuarioCorreo, boolean esAdmin) {
        Pago pago = pagoRepository.findFirstByBoletaIdOrderByFechaCreacionDesc(boletaId)
                .orElseThrow(() -> new EntityNotFoundException("No existe un pago asociado a la boleta #" + boletaId));

        if (!esAdmin && !pago.getUsuarioCorreo().equalsIgnoreCase(usuarioCorreo)) {
            throw new AccessDeniedException("No tienes permiso para reembolsar el pago de esta boleta.");
        }

        return ejecutarReembolso(pago, motivo);
    }

    private PagoResponse ejecutarReembolso(Pago pago, String motivo) {
        if (pago.getEstado() == EstadoPago.REEMBOLSADO) {
            return PagoResponse.fromEntity(pago);
        }
        if (pago.getEstado() != EstadoPago.APROBADO) {
            throw new IllegalStateException("Solo se pueden reembolsar pagos en estado APROBADO.");
        }

        pago.setEstado(EstadoPago.REEMBOLSADO);
        pago.setMotivoReembolso(
                (motivo != null && !motivo.isBlank()) ? motivo : "Reembolso por cancelación/devolución de orden"
        );
        pago.setMensajeGateway("Reembolso procesado hacia el medio de pago original.");
        return PagoResponse.fromEntity(pagoRepository.save(pago));
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarMisPagos(String usuarioCorreo) {
        return pagoRepository.findByUsuarioCorreoIgnoreCaseOrderByFechaCreacionDesc(usuarioCorreo)
                .stream()
                .map(PagoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagoResponse buscarPorBoleta(Long boletaId, String usuarioCorreo, boolean esStaff) {
        Pago pago = pagoRepository.findFirstByBoletaIdOrderByFechaCreacionDesc(boletaId)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró pago para la boleta #" + boletaId));

        if (!esStaff && !pago.getUsuarioCorreo().equalsIgnoreCase(usuarioCorreo)) {
            throw new AccessDeniedException("No tienes permiso para ver el pago de esta boleta.");
        }

        return PagoResponse.fromEntity(pago);
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarTodos(EstadoPago estado, MetodoPago metodoPago) {
        return pagoRepository.findAllByOrderByFechaCreacionDesc().stream()
                .filter(p -> estado == null || p.getEstado() == estado)
                .filter(p -> metodoPago == null || p.getMetodoPago() == metodoPago)
                .map(PagoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumenPagosResponse obtenerResumen() {
        List<Pago> todos = pagoRepository.findAll();

        long aprobados = 0;
        long rechazados = 0;
        long reembolsados = 0;
        long totalRecaudado = 0;
        long totalReembolsado = 0;

        Map<String, Long> porMetodo = new LinkedHashMap<>();
        for (MetodoPago m : MetodoPago.values()) {
            porMetodo.put(m.name(), 0L);
        }

        for (Pago p : todos) {
            if (p.getEstado() == EstadoPago.APROBADO) {
                aprobados++;
                totalRecaudado += p.getMonto();
                porMetodo.merge(p.getMetodoPago().name(), 1L, Long::sum);
            } else if (p.getEstado() == EstadoPago.REEMBOLSADO) {
                reembolsados++;
                totalReembolsado += p.getMonto();
            } else if (p.getEstado() == EstadoPago.RECHAZADO) {
                rechazados++;
            }
        }

        return new ResumenPagosResponse(
                todos.size(),
                aprobados,
                rechazados,
                reembolsados,
                totalRecaudado,
                totalReembolsado,
                totalRecaudado - totalReembolsado,
                porMetodo
        );
    }

    private String limpiarDigitos(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String soloNumeros = raw.replaceAll("\\D", "");
        if (soloNumeros.isEmpty()) return null;
        return soloNumeros.length() > 4
                ? soloNumeros.substring(soloNumeros.length() - 4)
                : soloNumeros;
    }
}