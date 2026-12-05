package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.repository.EventoAuditoriaRepository;
import com.modaexpress.auditoria.repository.AlertaSeguridadRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class DeteccionAmenazasService {

    private final EventoAuditoriaRepository eventoRepository;
    private final AlertaSeguridadRepository alertaRepository;

    @Value("${auditoria.intentos-maximos:5}")
    private int intentosMaximos;

    @Value("${auditoria.ventana-minutos:10}")
    private int ventanaMinutos;

    public DeteccionAmenazasService(
            EventoAuditoriaRepository eventoRepository,
            AlertaSeguridadRepository alertaRepository) {

        this.eventoRepository = eventoRepository;
        this.alertaRepository = alertaRepository;
    }

    // Clasificar automaticamente la severidad
    public NivelSeveridad clasificarSeveridad(TipoEvento tipo) {

        return switch (tipo) {

            case ACTIVIDAD_SOSPECHOSA ->
                NivelSeveridad.CRITICA;

            case POSIBLE_FUERZA_BRUTA,
                 CAMBIO_ROL,
                 USUARIO_ELIMINADO,
                 REEMBOLSO ->
                NivelSeveridad.ALTA;

            case ACCESO_DENEGADO,
                 TOKEN_INVALIDO,
                 CAMBIO_PRECIO,
                 AJUSTE_INVENTARIO,
                 LIMITE_SOLICITUDES_EXCEDIDO ->
                NivelSeveridad.MEDIA;

            case LOGIN_FALLIDO,
                 PAGO_RECHAZADO,
                 STOCK_INSUFICIENTE ->
                NivelSeveridad.BAJA;

            default ->
                NivelSeveridad.INFORMATIVA;
        };
    }

    // Analizar un evento registrado
    public void analizarEvento(EventoAuditoria evento) {

        if (evento.getTipoEvento() == TipoEvento.LOGIN_FALLIDO) {
            detectarFuerzaBruta(evento);
        }

        if (evento.getSeveridad() == NivelSeveridad.ALTA
                || evento.getSeveridad() == NivelSeveridad.CRITICA) {

            generarAlerta(
                evento,
                evento.getTipoEvento(),
                evento.getSeveridad(),
                "Evento de seguridad relevante",
                "Se registro un evento de tipo "
                    + evento.getTipoEvento(),
                0
            );
        }
    }

    // Detectar multiples intentos fallidos
    private void detectarFuerzaBruta(EventoAuditoria evento) {

        Instant desde = Instant.now()
            .minus(ventanaMinutos, ChronoUnit.MINUTES);

        String ip = evento.getDireccionIp();
        Long usuarioId = evento.getUsuarioId();

        long intentosIp = 0;
        long intentosUsuario = 0;

        if (ip != null && !ip.isBlank()) {

            intentosIp =
                eventoRepository
                    .countByTipoEventoAndDireccionIpAndFechaAfter(
                        TipoEvento.LOGIN_FALLIDO,
                        ip,
                        desde
                    );
        }

        if (usuarioId != null) {

            intentosUsuario =
                eventoRepository
                    .countByTipoEventoAndUsuarioIdAndFechaAfter(
                        TipoEvento.LOGIN_FALLIDO,
                        usuarioId,
                        desde
                    );
        }

        long intentosDetectados =
            Math.max(intentosIp, intentosUsuario);

        if (intentosDetectados < intentosMaximos) {
            return;
        }

        boolean alertaIpExistente =
            intentosIp >= intentosMaximos
            && alertaRepository
                .existsByTipoEventoAndDireccionIpAndFechaCreacionAfter(
                    TipoEvento.POSIBLE_FUERZA_BRUTA,
                    ip,
                    desde
                );

        boolean alertaUsuarioExistente =
            intentosUsuario >= intentosMaximos
            && alertaRepository
                .existsByTipoEventoAndUsuarioIdAndFechaCreacionAfter(
                    TipoEvento.POSIBLE_FUERZA_BRUTA,
                    usuarioId,
                    desde
                );

        if (alertaIpExistente || alertaUsuarioExistente) {
            return;
        }

        generarAlerta(
            evento,
            TipoEvento.POSIBLE_FUERZA_BRUTA,
            NivelSeveridad.ALTA,
            "Posible ataque de fuerza bruta",
            "Se detectaron multiples intentos fallidos "
                + "de autenticacion en los ultimos "
                + ventanaMinutos + " minutos.",
            (int) Math.min(intentosDetectados, Integer.MAX_VALUE)
        );
    }

    // Crear una alerta de seguridad
    private void generarAlerta(
            EventoAuditoria evento,
            TipoEvento tipoEvento,
            NivelSeveridad severidad,
            String titulo,
            String descripcion,
            int intentos) {

        AlertaSeguridad alerta = new AlertaSeguridad();

        alerta.setEventoOrigen(evento);
        alerta.setTipoEvento(tipoEvento);
        alerta.setSeveridad(severidad);
        alerta.setEstado(EstadoAlerta.PENDIENTE);
        alerta.setTitulo(titulo);
        alerta.setDescripcion(descripcion);
        alerta.setDireccionIp(evento.getDireccionIp());
        alerta.setUsuarioId(evento.getUsuarioId());
        alerta.setIntentosDetectados(intentos);

        alertaRepository.save(alerta);
    }
}