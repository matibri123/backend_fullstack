package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.dto.EstadisticasResponse;
import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.repository.EventoAuditoriaRepository;
import com.modaexpress.auditoria.repository.AlertaSeguridadRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;

@Service
public class EstadisticasService {

    private final EventoAuditoriaRepository eventoRepository;
    private final AlertaSeguridadRepository alertaRepository;

    public EstadisticasService(
            EventoAuditoriaRepository eventoRepository,
            AlertaSeguridadRepository alertaRepository) {

        this.eventoRepository = eventoRepository;
        this.alertaRepository = alertaRepository;
    }

    @Transactional(readOnly = true)
    public EstadisticasResponse obtenerEstadisticas() {

        Instant ultimas24Horas =
            Instant.now().minus(24, ChronoUnit.HOURS);

        Map<NivelSeveridad, Long> eventosPorSeveridad =
            new EnumMap<>(NivelSeveridad.class);

        Map<TipoEvento, Long> eventosPorTipo =
            new EnumMap<>(TipoEvento.class);

        // Contar eventos por severidad
        for (NivelSeveridad severidad :
                NivelSeveridad.values()) {

            eventosPorSeveridad.put(
                severidad,
                eventoRepository.countBySeveridad(severidad)
            );
        }

        // Contar eventos por tipo
        for (TipoEvento tipo : TipoEvento.values()) {

            eventosPorTipo.put(
                tipo,
                eventoRepository.countByTipoEvento(tipo)
            );
        }

        return new EstadisticasResponse(

            eventoRepository.count(),

            eventoRepository.countByFechaAfter(
                ultimas24Horas
            ),

            eventosPorTipo.get(TipoEvento.LOGIN_EXITOSO),

            eventosPorTipo.get(TipoEvento.LOGIN_FALLIDO),

            eventosPorTipo.get(TipoEvento.ACCESO_DENEGADO),

            eventosPorTipo.get(TipoEvento.TOKEN_INVALIDO),

            alertaRepository.count(),

            alertaRepository.countByEstado(
                EstadoAlerta.PENDIENTE
            ),

            alertaRepository.countByEstado(
                EstadoAlerta.EN_REVISION
            ),

            alertaRepository.countByEstado(
                EstadoAlerta.RESUELTA
            ),

            alertaRepository.countBySeveridad(
                NivelSeveridad.CRITICA
            ),

            alertaRepository.countBySeveridad(
                NivelSeveridad.ALTA
            ),

            eventosPorSeveridad,

            eventosPorTipo
        );
    }
}