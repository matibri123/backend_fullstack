package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.dto.EventoRequest;
import com.modaexpress.auditoria.dto.EventoResponse;
import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.repository.EventoAuditoriaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class AuditoriaService {

    private final EventoAuditoriaRepository eventoRepository;
    private final DeteccionAmenazasService deteccionService;

    public AuditoriaService(
            EventoAuditoriaRepository eventoRepository,
            DeteccionAmenazasService deteccionService) {

        this.eventoRepository = eventoRepository;
        this.deteccionService = deteccionService;
    }

    // Registrar un nuevo evento
    @Transactional
    public EventoResponse registrarEvento(EventoRequest request) {

        EventoAuditoria evento = new EventoAuditoria();

        evento.setUsuarioId(request.usuarioId());
        evento.setTipoEvento(request.tipoEvento());
        evento.setMicroservicio(request.microservicio());
        evento.setAccion(request.accion());
        evento.setRecurso(request.recurso());
        evento.setResultado(request.resultado());
        evento.setDireccionIp(request.direccionIp());

        // Generar correlationId si no fue enviado
        String correlationId = request.correlationId();

        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        evento.setCorrelationId(correlationId);

        // Determinar severidad automaticamente
        evento.setSeveridad(
            deteccionService.clasificarSeveridad(
                request.tipoEvento()
            )
        );

        // Guardar en MySQL
        EventoAuditoria guardado =
            eventoRepository.save(evento);

        // Analizar posibles amenazas
        deteccionService.analizarEvento(guardado);

        return EventoResponse.fromEntity(guardado);
    }

    // Obtener todos los eventos
    @Transactional(readOnly = true)
    public Page<EventoResponse> listarEventos(
            Pageable pageable) {

        return eventoRepository.findAll(pageable)
            .map(EventoResponse::fromEntity);
    }

    // Buscar evento por ID
    @Transactional(readOnly = true)
    public EventoResponse buscarPorId(Long id) {

        EventoAuditoria evento =
            eventoRepository.findById(id)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Evento de auditoria no encontrado"
                    )
                );

        return EventoResponse.fromEntity(evento);
    }

    // Filtrar por tipo de evento
    @Transactional(readOnly = true)
    public Page<EventoResponse> buscarPorTipo(
            TipoEvento tipo,
            Pageable pageable) {

        return eventoRepository
            .findByTipoEvento(tipo, pageable)
            .map(EventoResponse::fromEntity);
    }

    // Filtrar por severidad
    @Transactional(readOnly = true)
    public Page<EventoResponse> buscarPorSeveridad(
            NivelSeveridad severidad,
            Pageable pageable) {

        return eventoRepository
            .findBySeveridad(severidad, pageable)
            .map(EventoResponse::fromEntity);
    }

    // Filtrar por microservicio
    @Transactional(readOnly = true)
    public Page<EventoResponse> buscarPorMicroservicio(
            String microservicio,
            Pageable pageable) {

        return eventoRepository
            .findByMicroservicio(microservicio, pageable)
            .map(EventoResponse::fromEntity);
    }

    // Buscar eventos relacionados
    @Transactional(readOnly = true)
    public Page<EventoResponse> buscarPorCorrelationId(
            String correlationId,
            Pageable pageable) {

        return eventoRepository
            .findByCorrelationId(correlationId, pageable)
            .map(EventoResponse::fromEntity);
    }
}