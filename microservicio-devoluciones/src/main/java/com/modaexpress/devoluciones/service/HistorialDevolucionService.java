package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.model.Devolucion;
import com.modaexpress.devoluciones.model.EstadoDevolucion;
import com.modaexpress.devoluciones.model.HistorialDevolucion;
import com.modaexpress.devoluciones.repository.HistorialDevolucionRepository;
import com.modaexpress.devoluciones.dto.HistorialDevolucionResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
public class HistorialDevolucionService {

    private final HistorialDevolucionRepository repository;

    public HistorialDevolucionService(
            HistorialDevolucionRepository repository) {

        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(
            Devolucion devolucion,
            EstadoDevolucion estadoAnterior,
            EstadoDevolucion estadoNuevo,
            String accion,
            String responsable,
            String rolResponsable,
            String observaciones) {

        HistorialDevolucion historial =
            new HistorialDevolucion();

        historial.setDevolucion(devolucion);
        historial.setEstadoAnterior(estadoAnterior);
        historial.setEstadoNuevo(estadoNuevo);
        historial.setAccion(accion);
        historial.setResponsable(responsable);
        historial.setRolResponsable(rolResponsable);
        historial.setObservaciones(observaciones);

        historial.setCorrelationId(
            devolucion.getCorrelationId()
        );

        repository.save(historial);
    }

    @Transactional(readOnly = true)
    public Page<HistorialDevolucionResponse> listar(
            Long devolucionId,
            Pageable pageable) {

        return repository
            .findByDevolucion_Id(
                devolucionId,
                pageable
            )
            .map(HistorialDevolucionResponse::fromEntity);
    }
}
