package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.dto.AlertaResponse;
import com.modaexpress.auditoria.dto.RevisarAlertaRequest;
import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.repository.AlertaSeguridadRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class AlertaService {

    private final AlertaSeguridadRepository alertaRepository;

    public AlertaService(
            AlertaSeguridadRepository alertaRepository) {

        this.alertaRepository = alertaRepository;
    }

    // Obtener todas las alertas
    @Transactional(readOnly = true)
    public Page<AlertaResponse> listarAlertas(
            Pageable pageable) {

        return alertaRepository.findAll(pageable)
            .map(AlertaResponse::fromEntity);
    }

    // Buscar alerta por ID
    @Transactional(readOnly = true)
    public AlertaResponse buscarPorId(Long id) {

        AlertaSeguridad alerta =
            alertaRepository.findById(id)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alerta de seguridad no encontrada"
                    )
                );

        return AlertaResponse.fromEntity(alerta);
    }

    // Filtrar alertas por estado
    @Transactional(readOnly = true)
    public Page<AlertaResponse> buscarPorEstado(
            EstadoAlerta estado,
            Pageable pageable) {

        return alertaRepository
            .findByEstado(estado, pageable)
            .map(AlertaResponse::fromEntity);
    }

    // Filtrar alertas por severidad
    @Transactional(readOnly = true)
    public Page<AlertaResponse> buscarPorSeveridad(
            NivelSeveridad severidad,
            Pageable pageable) {

        return alertaRepository
            .findBySeveridad(severidad, pageable)
            .map(AlertaResponse::fromEntity);
    }

    // Actualizar el estado de una alerta
    @Transactional
    public AlertaResponse revisarAlerta(
            Long id,
            RevisarAlertaRequest request,
            String administrador) {

        AlertaSeguridad alerta =
            alertaRepository.findById(id)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alerta de seguridad no encontrada"
                    )
                );

        if (administrador == null || administrador.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Administrador no identificado"
            );
        }

        if (alerta.getEstado() == EstadoAlerta.RESUELTA) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "La alerta ya se encuentra resuelta"
            );
        }

        if (request.estado() == EstadoAlerta.PENDIENTE) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No se permite regresar al estado pendiente"
            );
        }

        alerta.setEstado(request.estado());
        alerta.setObservaciones(request.observaciones());
        alerta.setFechaRevision(Instant.now());
        alerta.setRevisadoPor(administrador);

        AlertaSeguridad actualizada =
            alertaRepository.save(alerta);

        return AlertaResponse.fromEntity(actualizada);
    }
}