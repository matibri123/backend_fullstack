package com.modaexpress.envios.service;

import com.modaexpress.envios.dto.*;
import com.modaexpress.envios.model.*;
import com.modaexpress.envios.repository.EnvioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class EnvioService {
    private final EnvioRepository envioRepository;

    public EnvioService(EnvioRepository envioRepository) {
        this.envioRepository = envioRepository;
    }

    public CotizacionResponse cotizar(CotizacionRequest req) {
        TipoDespacho tipo = parsearTipo(req.tipoDespacho());
        String regionNorm = req.region().trim().toLowerCase();
        int costoBase;
        int diasBase;

        if (regionNorm.contains("metropolitana") || regionNorm.contains("santiago") || regionNorm.equals("rm")) {
            costoBase = 3500;
            diasBase = 2;
        } else if (regionNorm.contains("valparaiso") || regionNorm.contains("valparaíso") || regionNorm.contains("ohiggins") || regionNorm.contains("o'higgins")) {
            costoBase = 4500;
            diasBase = 3;
        } else {
            costoBase = 6500;
            diasBase = 5;
        }

        if (tipo == TipoDespacho.EXPRESS) {
            costoBase += 2500;
            diasBase = Math.max(1, diasBase - 1);
        }

        return new CotizacionResponse(req.region().trim(), req.comuna().trim(), tipo.name(), costoBase, diasBase, LocalDate.now().plusDays(diasBase));
    }

    @Transactional
    public Envio crear(CrearEnvioRequest req, String correoUsuario) {
        return envioRepository.findByBoletaId(req.boletaId()).orElseGet(() -> {
            CotizacionResponse cotizacion = cotizar(new CotizacionRequest(req.region(), req.comuna(), req.tipoDespacho()));
            Envio envio = new Envio();
            envio.setBoletaId(req.boletaId());
            envio.setUsuarioCorreo(correoUsuario);
            envio.setDireccion(req.direccion().trim());
            envio.setComuna(req.comuna().trim());
            envio.setRegion(req.region().trim());
            envio.setTipoDespacho(TipoDespacho.valueOf(cotizacion.tipoDespacho()));
            envio.setCosto(cotizacion.costo());
            envio.setEstado(EstadoEnvio.PENDIENTE);
            envio.setFechaCreacion(LocalDateTime.now());
            envio.setFechaEstimada(cotizacion.fechaEstimada());
            envio.setCodigoSeguimiento("ME-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            return envioRepository.save(envio);
        });
    }

    @Transactional(readOnly = true)
    public List<Envio> listarTodos() { return envioRepository.findAllByOrderByFechaCreacionDesc(); }

    @Transactional(readOnly = true)
    public List<Envio> listarMisEnvios(String correoUsuario) { return envioRepository.findByUsuarioCorreoOrderByFechaCreacionDesc(correoUsuario); }

    @Transactional(readOnly = true)
    public Envio buscarPorCodigo(String codigo) {
        return envioRepository.findByCodigoSeguimientoIgnoreCase(codigo.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Código de seguimiento no encontrado"));
    }

    @Transactional(readOnly = true)
    public Envio buscarPorBoleta(Long boletaId) {
        return envioRepository.findByBoletaId(boletaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Envío no encontrado para la boleta"));
    }

    @Transactional
    public Envio actualizarEstado(Long id, String nuevoEstadoTxt) {
        Envio envio = envioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Envío no encontrado"));
        EstadoEnvio nuevoEstado;
        try {
            nuevoEstado = EstadoEnvio.valueOf(nuevoEstadoTxt.trim().toUpperCase());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado de envío inválido");
        }
        if (nuevoEstado == EstadoEnvio.DESPACHADO && envio.getFechaDespacho() == null) {
            envio.setFechaDespacho(LocalDateTime.now());
        }
        envio.setEstado(nuevoEstado);
        return envioRepository.save(envio);
    }

    private TipoDespacho parsearTipo(String tipo) {
        if (tipo == null || tipo.isBlank()) return TipoDespacho.ESTANDAR;
        try { return TipoDespacho.valueOf(tipo.trim().toUpperCase()); } catch (Exception e) { return TipoDespacho.ESTANDAR; }
    }
}
