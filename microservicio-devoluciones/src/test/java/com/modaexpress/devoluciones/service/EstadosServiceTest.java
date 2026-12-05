package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.model.*;
import com.modaexpress.devoluciones.exception.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EstadosServiceTest {

    private final EstadoDevolucionService devoluciones =
        new EstadoDevolucionService();

    private final EstadoReembolsoService reembolsos =
        new EstadoReembolsoService();

    @Test
    void permiteRevisarSolicitud() {

        assertTrue(devoluciones.esTransicionPermitida(
            EstadoDevolucion.SOLICITADA,
            EstadoDevolucion.EN_REVISION
        ));
    }

    @Test
    void permiteAprobarDevolucion() {

        assertTrue(devoluciones.esTransicionPermitida(
            EstadoDevolucion.EN_REVISION,
            EstadoDevolucion.APROBADA
        ));
    }

    @Test
    void permiteRechazarDevolucion() {

        assertTrue(devoluciones.esTransicionPermitida(
            EstadoDevolucion.EN_REVISION,
            EstadoDevolucion.RECHAZADA
        ));
    }

    @Test
    void impideFinalizarSolicitudDirectamente() {

        assertThrows(
            ConflictoDevolucionException.class,
            () -> devoluciones.validarTransicion(
                EstadoDevolucion.SOLICITADA,
                EstadoDevolucion.FINALIZADA
            )
        );
    }

    @Test
    void impideReabrirDevolucionFinalizada() {

        assertFalse(devoluciones.esTransicionPermitida(
            EstadoDevolucion.FINALIZADA,
            EstadoDevolucion.EN_REVISION
        ));
    }

    @Test
    void impideReabrirDevolucionCancelada() {

        assertFalse(devoluciones.esTransicionPermitida(
            EstadoDevolucion.CANCELADA,
            EstadoDevolucion.SOLICITADA
        ));
    }

    @Test
    void permiteIniciarReembolso() {

        assertTrue(reembolsos.esTransicionPermitida(
            EstadoReembolso.PENDIENTE,
            EstadoReembolso.EN_PROCESAMIENTO
        ));
    }

    @Test
    void permiteCompletarReembolso() {

        assertTrue(reembolsos.esTransicionPermitida(
            EstadoReembolso.EN_PROCESAMIENTO,
            EstadoReembolso.COMPLETADO
        ));
    }

    @Test
    void permiteConciliarReembolsoIncierto() {

        assertTrue(reembolsos.esTransicionPermitida(
            EstadoReembolso.EN_PROCESAMIENTO,
            EstadoReembolso.EN_CONCILIACION
        ));
    }

    @Test
    void permiteConfirmarReembolsoConciliado() {

        assertTrue(reembolsos.esTransicionPermitida(
            EstadoReembolso.EN_CONCILIACION,
            EstadoReembolso.COMPLETADO
        ));
    }

    @Test
    void impideRepetirReembolsoCompletado() {

        assertThrows(
            ConflictoDevolucionException.class,
            () -> reembolsos.validarTransicion(
                EstadoReembolso.COMPLETADO,
                EstadoReembolso.EN_PROCESAMIENTO
            )
        );
    }

    @Test
    void impideCompletarReembolsoSinProcesarlo() {

        assertFalse(reembolsos.esTransicionPermitida(
            EstadoReembolso.PENDIENTE,
            EstadoReembolso.COMPLETADO
        ));
    }

    @Test
    void impideReintentarReembolsoFallido() {

        assertFalse(reembolsos.esTransicionPermitida(
            EstadoReembolso.FALLIDO,
            EstadoReembolso.EN_PROCESAMIENTO
        ));
    }

    @Test
    void rechazaEstadosNulos() {

        assertFalse(reembolsos.esTransicionPermitida(
            null,
            EstadoReembolso.COMPLETADO
        ));

        assertFalse(devoluciones.esTransicionPermitida(
            EstadoDevolucion.SOLICITADA,
            null
        ));
    }

    @Test
    void reconoceEstadosFinales() {

        assertTrue(reembolsos.esEstadoFinal(
            EstadoReembolso.COMPLETADO
        ));

        assertTrue(reembolsos.esEstadoFinal(
            EstadoReembolso.FALLIDO
        ));

        assertTrue(reembolsos.esEstadoFinal(
            EstadoReembolso.CANCELADO
        ));

        assertFalse(reembolsos.esEstadoFinal(
            EstadoReembolso.EN_CONCILIACION
        ));
    }
}
