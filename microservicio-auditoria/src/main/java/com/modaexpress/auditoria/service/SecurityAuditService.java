package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.dto.EventoRequest;
import com.modaexpress.auditoria.model.TipoEvento;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class SecurityAuditService {

    private static final Logger logger =
            LoggerFactory.getLogger(SecurityAuditService.class);

    private final AuditoriaService auditoriaService;

    private final int limitePorMinuto;

    private long inicioVentana = System.nanoTime();

    private int registrosVentana = 0;

    private boolean limiteNotificado = false;

    public SecurityAuditService(
            AuditoriaService auditoriaService,
            @Value("${auditoria.seguridad.limite-registros-minuto:100}")
            int limitePorMinuto) {

        this.auditoriaService = auditoriaService;
        this.limitePorMinuto = Math.max(1, limitePorMinuto);
    }

    private synchronized boolean permitirRegistro() {

        long ahora = System.nanoTime();

        // Reiniciar la ventana cada 60 segundos
        if (ahora - inicioVentana >= 60_000_000_000L) {

            inicioVentana = ahora;
            registrosVentana = 0;
            limiteNotificado = false;
        }

        if (registrosVentana >= limitePorMinuto) {

            if (!limiteNotificado) {

                logger.warn(
                    "Limite de registros automaticos de seguridad alcanzado."
                );

                limiteNotificado = true;
            }

            return false;
        }

        registrosVentana++;

        return true;
    }

    public void registrarIncidente(
            TipoEvento tipoEvento,
            String accion,
            HttpServletRequest request) {

        if (!permitirRegistro()) {
            return;
        }

        try {

            EventoRequest evento = new EventoRequest(
                    null,
                    tipoEvento,
                    "microservicio-auditoria",
                    limitar(accion, 120),
                    limitar(request.getRequestURI(), 150),
                    "RECHAZADO",
                    limitar(request.getRemoteAddr(), 45),
                    UUID.randomUUID().toString()
            );

            auditoriaService.registrarEvento(evento);

            logger.warn(
                    "Incidente de seguridad registrado: {}",
                    tipoEvento
            );

        } catch (Exception ex) {

            logger.error(
                    "No fue posible registrar el incidente: {}",
                    tipoEvento
            );
        }
    }

    private String limitar(
            String valor,
            int longitudMaxima) {

        if (valor == null) {
            return null;
        }

        return valor.length() <= longitudMaxima
                ? valor
                : valor.substring(0, longitudMaxima);
    }
}