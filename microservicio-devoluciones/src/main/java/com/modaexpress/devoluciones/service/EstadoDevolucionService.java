package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.model.EstadoDevolucion;
import com.modaexpress.devoluciones.exception.ConflictoDevolucionException;
import com.modaexpress.devoluciones.exception.OperacionInvalidaException;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

@Service
public class EstadoDevolucionService {

    private static final Map<EstadoDevolucion, Set<EstadoDevolucion>>
        TRANSICIONES = Map.of(

        EstadoDevolucion.SOLICITADA,
        Set.of(
            EstadoDevolucion.EN_REVISION,
            EstadoDevolucion.CANCELADA
        ),

        EstadoDevolucion.EN_REVISION,
        Set.of(
            EstadoDevolucion.APROBADA,
            EstadoDevolucion.RECHAZADA,
            EstadoDevolucion.CANCELADA
        ),

        EstadoDevolucion.APROBADA,
        Set.of(
            EstadoDevolucion.PRODUCTO_RECIBIDO,
            EstadoDevolucion.CANCELADA
        ),

        EstadoDevolucion.PRODUCTO_RECIBIDO,
        Set.of(
            EstadoDevolucion.EN_PROCESAMIENTO
        ),

        EstadoDevolucion.EN_PROCESAMIENTO,
        Set.of(
            EstadoDevolucion.FINALIZADA
        ),

        EstadoDevolucion.FINALIZADA,
        Set.of(),

        EstadoDevolucion.RECHAZADA,
        Set.of(),

        EstadoDevolucion.CANCELADA,
        Set.of()
    );

    public boolean esTransicionPermitida(
            EstadoDevolucion estadoActual,
            EstadoDevolucion estadoNuevo) {

        if (estadoActual == null || estadoNuevo == null) {
            return false;
        }

        return TRANSICIONES
            .getOrDefault(estadoActual, Set.of())
            .contains(estadoNuevo);
    }

    public void validarTransicion(
            EstadoDevolucion estadoActual,
            EstadoDevolucion estadoNuevo) {

        if (estadoActual == null || estadoNuevo == null) {

            throw new OperacionInvalidaException(
                "Los estados de devolucion son obligatorios"
            );
        }

        if (!esTransicionPermitida(
                estadoActual,
                estadoNuevo)) {

            throw new ConflictoDevolucionException(
                "Transicion no permitida desde "
                + estadoActual
                + " hacia "
                + estadoNuevo
            );
        }
    }

    public boolean esEstadoFinal(
            EstadoDevolucion estado) {

        return estado == EstadoDevolucion.FINALIZADA
            || estado == EstadoDevolucion.RECHAZADA
            || estado == EstadoDevolucion.CANCELADA;
    }

    public boolean puedeCancelar(
            EstadoDevolucion estado) {

        return esTransicionPermitida(
            estado,
            EstadoDevolucion.CANCELADA
        );
    }

    public Set<EstadoDevolucion>
            obtenerTransicionesPermitidas(
                EstadoDevolucion estado) {

        if (estado == null) {
            return Set.of();
        }

        return TRANSICIONES.getOrDefault(
            estado,
            Set.of()
        );
    }
}
