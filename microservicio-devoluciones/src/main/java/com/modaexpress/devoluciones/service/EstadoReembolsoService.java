package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.model.EstadoReembolso;
import com.modaexpress.devoluciones.exception.ConflictoDevolucionException;
import com.modaexpress.devoluciones.exception.OperacionInvalidaException;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

@Service
public class EstadoReembolsoService {

    private static final Map<EstadoReembolso, Set<EstadoReembolso>>
        TRANSICIONES = Map.of(

            EstadoReembolso.PENDIENTE,
            Set.of(
                EstadoReembolso.EN_PROCESAMIENTO,
                EstadoReembolso.CANCELADO
            ),

            EstadoReembolso.EN_PROCESAMIENTO,
            Set.of(
                EstadoReembolso.COMPLETADO,
                EstadoReembolso.FALLIDO,
                EstadoReembolso.EN_CONCILIACION
            ),

            EstadoReembolso.EN_CONCILIACION,
            Set.of(
                EstadoReembolso.COMPLETADO,
                EstadoReembolso.FALLIDO
            ),

            EstadoReembolso.FALLIDO,
            Set.of(),

            EstadoReembolso.COMPLETADO,
            Set.of(),

            EstadoReembolso.CANCELADO,
            Set.of()
        );

    public boolean esTransicionPermitida(
            EstadoReembolso actual,
            EstadoReembolso nuevo) {

        if (actual == null || nuevo == null) {
            return false;
        }

        return TRANSICIONES
            .getOrDefault(actual, Set.of())
            .contains(nuevo);
    }

    public void validarTransicion(
            EstadoReembolso actual,
            EstadoReembolso nuevo) {

        if (actual == null || nuevo == null) {

            throw new OperacionInvalidaException(
                "Los estados del reembolso son obligatorios"
            );
        }

        if (!esTransicionPermitida(actual, nuevo)) {

            throw new ConflictoDevolucionException(
                "Transicion de reembolso no permitida desde "
                + actual
                + " hacia "
                + nuevo
            );
        }
    }

    public boolean esEstadoFinal(
            EstadoReembolso estado) {

        return estado == EstadoReembolso.COMPLETADO
            || estado == EstadoReembolso.CANCELADO
            || estado == EstadoReembolso.FALLIDO;
    }

    public boolean requiereConciliacion(
            EstadoReembolso estado) {

        return estado == EstadoReembolso.EN_CONCILIACION
            || estado == EstadoReembolso.EN_PROCESAMIENTO;
    }

    public Set<EstadoReembolso> obtenerTransicionesPermitidas(
            EstadoReembolso estado) {

        if (estado == null) {
            return Set.of();
        }

        return TRANSICIONES.getOrDefault(
            estado,
            Set.of()
        );
    }
}
